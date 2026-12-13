import argparse
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import html
from http.client import HTTPConnection
from http.cookies import SimpleCookie
from pathlib import Path
import re
import secrets
from urllib.parse import parse_qs, urlencode, urlsplit


class Browser:
    def __init__(self, base_url, cookie="", token=""):
        self.url = base_url
        self.cookie = cookie
        self.token = token

    def request(self, method, path, fields=None):
        headers = {"Cookie": self.cookie} if self.cookie else {}
        body = None
        if fields is not None:
            headers["Content-Type"] = "application/x-www-form-urlencoded"
            body = urlencode(fields).encode("ascii")
        connection = HTTPConnection(self.url.hostname, self.url.port, timeout=15)
        try:
            connection.request(method, self.url.path.rstrip("/") + path, body=body, headers=headers)
            response = connection.getresponse()
            cookie = response.getheader("Set-Cookie")
            if cookie:
                parsed = SimpleCookie(cookie)
                self.cookie = "JSESSIONID=" + parsed["JSESSIONID"].value
                assert parsed["JSESSIONID"]["httponly"] and parsed["JSESSIONID"]["samesite"].lower() == "lax"
            content_type = response.getheader("Content-Type", "").lower()
            if content_type.startswith("text/html"):
                assert "charset=utf-8" in content_type
            return response.status, response.read().decode("utf-8"), response.getheader("Location")
        finally:
            connection.close()

    def expect(self, method, path, status, fields=None, *, contains=(), absent=(), location=None):
        actual, body, redirect = self.request(method, path, fields)
        assert actual == status, (method, path, actual, status)
        for value in contains:
            assert value in body, (method, path, "missing", value)
        for value in absent:
            assert value not in body, (method, path, "unexpected", value)
        if location:
            assert redirect == self.url.path.rstrip("/") + location, (path, redirect)
        return body

    def form(self, path, status, fields=None, **checks):
        return self.expect("POST", path, status, {**(fields or {}), "csrfToken": self.token}, **checks)

    def login(self, name, password):
        page = self.expect("GET", "/login", 200, contains=("Вход для сотрудников", "Прокат снаряжения"))
        self.token = csrf(page)
        old_cookie = self.cookie
        self.form("/login", 303, {"username": name, "password": password}, location="/rentals")
        assert old_cookie and self.cookie != old_cookie, "Session ID must change after login"
        token = csrf(self.expect("GET", "/rentals", 200, contains=("Разделы", "Журнал выдач")))
        assert token != self.token, "CSRF token must change after login"
        self.token = token

    def lookup(self, path, query, label):
        page = self.expect("GET", path + "?" + urlencode({"q": query}), 200)
        match = re.search(r"<td>(\d+)</td>\s*<td>" + re.escape(html.escape(label)) + r"</td>", page)
        assert match, (path, label)
        return match.group(1)

    def correction(self, kind, record_id, **checks):
        fields = {"kind": kind, "id": record_id}
        page = self.expect("GET", "/admin/correct?" + urlencode(fields), 200, **checks)
        version = re.search(r'name="recordVersion" value="([a-f0-9]{64})"', page)
        assert version, "Missing record version"
        return {**fields, "recordVersion": version.group(1)}


@dataclass(frozen=True)
class RentalFixture:
    client_id: str
    item_id: str
    item_name: str


def csrf(page):
    match = re.search(r'name="csrfToken" value="([A-Za-z0-9_-]+)"', page)
    assert match, "Missing CSRF token"
    return match.group(1)


def verify_access(url, passwords):
    guest = Browser(url)
    guest.expect("GET", "/health/live", 200, contains=("ok",))
    guest.expect("GET", "/health/ready", 200, contains=("ok",))
    guest.expect("GET", "/assets/style.css", 200, contains=(".issue-form",))
    for path in ("/", "/clients", "/equipment", "/rentals", "/admin/audit"):
        guest.expect("GET", path, 303, location="/login")
    guest.expect("POST", "/login", 403, {"username": "admin", "password": passwords["admin"]},
                 contains=("Ко входу",))
    guest.token = csrf(guest.expect("GET", "/login", 200, absent=("Журнал действий",)))
    guest.form("/login", 401, {"username": "admin", "password": "wrong-test-password"},
               contains=("Не удалось войти",))
    guest.expect("GET", "/clients", 303, location="/login")

    operator = Browser(url)
    operator.login("operator", passwords["operator"])
    operator.expect("GET", "/login", 303, location="/rentals")
    operator.expect("GET", "/admin/audit", 403)
    operator.expect("GET", "/admin/correct?kind=clients&id=1", 403)
    operator.expect("GET", "/logout", 405)
    operator.expect("GET", "/rentals/return", 405)
    operator.expect("GET", "/missing", 404, contains=("Прокат снаряжения",))
    operator.expect("POST", "/clients", 403, {"fullName": "Гость", "phone": "+79001234567"})
    operator.expect("GET", "/equipment", 200, absent=("Журнал действий",))

    admin = Browser(url)
    admin.login("admin", passwords["admin"])
    for path, title in (("/clients", "Клиенты"), ("/equipment", "Снаряжение"), ("/admin/audit", "Журнал действий")):
        admin.expect("GET", path, 200, contains=(title,))
    admin.expect("GET", "/admin/correct?kind=invalid&id=1", 404)
    print("PASS: public assets, guest access, wrong password, roles, session rotation, CSRF, 404 and 405")
    return guest, operator, admin


def verify_catalog(operator, admin):
    suffix = secrets.token_hex(4)
    prefix = "Тест-" + suffix
    name = prefix + " <Клиент & Склад>"
    digits = f"{int(suffix, 16) % 10_000_000:07d}"
    phone = f"+7 (901) {digits[:3]}-{digits[3:5]}-{digits[5:]}"
    inventory = prefix + "-01%_"
    item = prefix + " Палатка"
    second_inventory = prefix + "-02"
    second_item = prefix + " Тент"

    operator.form("/clients", 400, {"fullName": name, "phone": "abc"}, contains=("К клиентам",))
    operator.form("/clients", 400, {"fullName": "я" * 161, "phone": phone})
    operator.form("/clients", 303, {"fullName": name, "phone": phone}, location="/clients")
    client_id = operator.lookup("/clients", prefix.lower(), name)
    assert operator.lookup("/clients", "7901" + digits, name) == client_id
    assert operator.lookup("/clients", "(901) " + digits[:3], name) == client_id
    operator.expect("GET", "/clients?" + urlencode({"q": "Слово7901" + digits}), 200,
                    contains=("Клиенты не найдены",))
    operator.expect("GET", "/clients?page=bad", 400)
    operator.expect("GET", "/clients?" + urlencode({"q": "я" * 101}), 400)

    original = admin.correction("clients", client_id, contains=(html.escape(name),))
    updated_name = prefix + " Исправлено"
    admin.form("/admin/correct", 303, {**original, "fullName": updated_name, "phone": phone},
               location="/clients")
    admin.form("/admin/correct", 409, {**original, "fullName": name, "phone": "+79010000000"},
               contains=("Запись уже изменилась", "Открыть актуальную запись"))
    assert admin.lookup("/clients", "7901" + digits, updated_name) == client_id

    operator.form("/equipment", 400, {"name": " ", "inventoryNumber": inventory},
                  contains=("К снаряжению",))
    operator.form("/equipment", 303, {"name": item, "inventoryNumber": inventory}, location="/equipment")
    operator.form("/equipment", 409, {"name": "Дубликат", "inventoryNumber": inventory})
    item_id = operator.lookup("/equipment", inventory.lower(), item)
    operator.form("/equipment", 303, {"name": second_item, "inventoryNumber": second_inventory})
    second_id = operator.lookup("/equipment", second_inventory, second_item)
    operator.expect("GET", "/equipment?" + urlencode({"q": "%_"}), 200,
                    contains=(item,), absent=(second_item,))
    second = admin.correction("equipment", second_id)
    admin.form("/admin/correct", 409, {**second, "name": second_item, "inventoryNumber": inventory},
               contains=("Этот инвентарный номер уже используется", "Открыть актуальную запись"))
    admin.lookup("/equipment", second_inventory, second_item)
    admin.form("/admin/correct", 303,
               {**second, "name": second_item + " обновлён", "inventoryNumber": second_inventory},
               location="/equipment")
    admin.lookup("/equipment", second_inventory, second_item + " обновлён")

    for index in range(50):
        operator.form("/clients", 303, {"fullName": f"{prefix} {index}", "phone": "+79001234567"})
    query = prefix + " "
    first = operator.expect("GET", "/clients?" + urlencode({"q": query}), 200, contains=("Страница 1", "Далее"))
    next_link = re.search(r'<a href="([^"]+)">Далее</a>', first).group(1)
    assert parse_qs(urlsplit(html.unescape(next_link)).query) == {"page": ["2"], "q": [query.strip()]}
    operator.expect("GET", "/clients?" + urlencode({"page": 2, "q": query}), 200,
                    contains=("Страница 2", "Назад"))
    operator.expect("GET", "/clients?" + urlencode({"page": 4, "q": query}), 200,
                    contains=("Клиенты не найдены", "Страница 4", "Назад"))
    rentals = operator.expect("GET", "/rentals", 200, contains=("Найти клиента",))
    assert f"{prefix} 49 ·" not in rentals
    operator.expect("GET", "/rentals?" + urlencode({"clientQ": f"{prefix} 49", "equipmentQ": inventory}), 200,
                    contains=(f"{prefix} 49 ·", inventory, 'name="equipmentId"'))
    operator.expect("GET", "/rentals?" + urlencode({"clientQ": prefix + " несуществующий"}), 200,
                    contains=("По запросу нет клиентов или свободного снаряжения",), absent=('name="equipmentId"',))
    print("PASS: Cyrillic, normalization, literal search, validation, pagination, form filtering and stale edits")
    return RentalFixture(client_id, item_id, item)


def active_rental_id(page, item_name):
    rows = re.findall(r"<tr>.*?</tr>", page, re.S)
    row = next(row for row in rows if item_name in row and 'name="rentalId"' in row)
    return re.search(r'name="rentalId" value="(\d+)"', row).group(1)


def parallel_post(browsers, path, fields):
    def attempt(browser):
        copy = Browser(browser.url, browser.cookie, browser.token)
        return copy.request("POST", path, {**fields, "csrfToken": copy.token})[0]

    with ThreadPoolExecutor(max_workers=2) as workers:
        return sorted(workers.map(attempt, browsers))


def verify_rentals(operator, admin, fixture):
    today = datetime.now(timezone(timedelta(hours=3))).date()
    issue = today - timedelta(days=2)
    due = today - timedelta(days=1)
    tomorrow = today + timedelta(days=1)
    item = fixture.item_name
    rental = {"clientId": fixture.client_id, "equipmentId": fixture.item_id,
              "issueDate": issue.isoformat(), "plannedReturnDate": due.isoformat()}

    invalid_rentals = [
        ({"clientId": "0"}, 400),
        ({"clientId": "9223372036854775807"}, 404),
        ({"equipmentId": "9223372036854775807"}, 404),
        ({"plannedReturnDate": "+999999-01-01"}, 400),
        ({"plannedReturnDate": (issue - timedelta(days=1)).isoformat()}, 400),
        ({"issueDate": tomorrow.isoformat(), "plannedReturnDate": tomorrow.isoformat()}, 400),
    ]
    for override, status in invalid_rentals:
        operator.form("/rentals", status, {**rental, **override})

    assert parallel_post((operator, admin), "/rentals", rental) == [303, 409], "An item must only be issued once"
    operator.form("/rentals", 409, rental, contains=("Снаряжение уже выдано",))
    page = operator.expect("GET", "/rentals?overdue=1", 200, contains=(item, "Просрочено",),
                           absent=(f'<option value="{fixture.item_id}">{item}',))
    rental_id = active_rental_id(page, item)
    correction = admin.correction("rentals", rental_id)
    operator.form("/admin/correct", 403, {**correction, "plannedReturnDate": today.isoformat()})
    admin.form("/admin/correct", 400, {**correction, "plannedReturnDate": (issue - timedelta(days=1)).isoformat()})
    admin.form("/admin/correct", 303, {**correction, "plannedReturnDate": today.isoformat()}, location="/rentals")
    operator.expect("GET", "/rentals?overdue=1", 200, absent=(item,))
    stale_after_return = admin.correction("rentals", rental_id)

    returns = {"rentalId": rental_id, "actualReturnDate": today.isoformat()}
    operator.form("/rentals/return", 404, {**returns, "rentalId": "9223372036854775807"})
    operator.form("/rentals/return", 400, {**returns, "actualReturnDate": tomorrow.isoformat()})
    operator.form("/rentals/return", 400, {**returns, "actualReturnDate": (issue - timedelta(days=1)).isoformat()})
    assert parallel_post((operator, admin), "/rentals/return", returns) == [303, 409], "Return must be recorded once"
    operator.form("/rentals/return", 409, returns, contains=("уже возвращено",))
    admin.form("/admin/correct", 409, {**stale_after_return, "plannedReturnDate": tomorrow.isoformat()},
               contains=("Запись уже изменилась",))

    operator.expect("GET", "/rentals?" + urlencode({"equipmentQ": item}), 200,
                    contains=("Возвращено", f'<option value="{fixture.item_id}">{item}'))
    operator.form("/rentals", 409, rental, contains=("Дата новой выдачи должна быть не раньше",))
    admin.form("/rentals", 303, {**rental, "issueDate": today.isoformat(), "plannedReturnDate": today.isoformat()})
    second_page = admin.expect("GET", "/rentals", 200, contains=(item, "На руках"))
    second_id = active_rental_id(second_page, item)
    assert second_id != rental_id, "Reissue must create a new history entry"
    admin.form("/rentals/return", 303, {**returns, "rentalId": second_id})
    admin.expect("GET", "/admin/audit", 200,
                 contains=("Исправление", "Возврат", "operator", "admin", f"{due} → {today}", "Далее"))
    admin.expect("GET", "/admin/audit?page=2", 200, contains=("Страница 2", "Назад"))
    print("PASS: date limits, concurrent checkout and return, overdue filtering, reissue and audit")


def verify_logout(guest, operator, admin):
    for browser in (operator, admin):
        browser.form("/logout", 303, location="/login")
        browser.expect("GET", "/clients", 303, location="/login")
        browser.form("/clients", 303, {"fullName": "Гость", "phone": "+79001234567"}, location="/login")

    metrics = guest.expect("GET", "/health/metrics", 200, contains=(
        "rental_http_requests_total", "rental_http_client_errors_total", "rental_http_server_errors_total 0"))
    assert re.search(r"rental_http_client_errors_total [1-9]\d*", metrics)
    print("PASS: logout invalidates both sessions and the scenarios produced no 5xx responses")


def main():
    parser = argparse.ArgumentParser(description="Run scenarios against an isolated local test database")
    parser.add_argument("--url", default="http://127.0.0.1:8080")
    parser.add_argument("--logins", type=Path, default=Path(".secrets/demo-logins.txt"))
    args = parser.parse_args()
    url = urlsplit(args.url)
    if url.scheme != "http" or url.hostname not in ("127.0.0.1", "localhost") or url.query or url.fragment:
        parser.error("Use a local HTTP test instance")

    passwords = dict(line.split("\t") for line in args.logins.read_text(encoding="utf-8").splitlines())
    guest, operator, admin = verify_access(url, passwords)
    fixture = verify_catalog(operator, admin)
    verify_rentals(operator, admin, fixture)
    verify_logout(guest, operator, admin)


if __name__ == "__main__":
    main()
