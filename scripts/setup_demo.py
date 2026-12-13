import argparse
import base64
import getpass
import hashlib
import os
from pathlib import Path
import re
import secrets


def write_secret(path, value):
    descriptor = os.open(path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    try:
        with os.fdopen(descriptor, "w", encoding="utf-8", newline="\n") as file:
            file.write(value)
    except BaseException:
        path.unlink(missing_ok=True)
        raise


def account_record(username, role, password):
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 600_000)
    return "\t".join((username, role, base64.b64encode(salt).decode(), base64.b64encode(digest).decode()))


def main():
    parser = argparse.ArgumentParser(description="Prepare local credentials for the rental application")
    parser.add_argument("--existing-db", action="store_true", help="reuse the password of an existing PostgreSQL volume")
    parser.add_argument("--directory", type=Path, default=Path(".secrets"))
    parser.add_argument("--staff", nargs="+", metavar="USER:ROLE")
    args = parser.parse_args()

    users = {}
    for spec in args.staff or ("admin:ADMIN", "operator:OPERATOR"):
        username, _, role = spec.partition(":")
        if (not re.fullmatch(r"[a-zA-Z0-9._-]{1,48}", username) or username == "console"
                or role not in ("ADMIN", "OPERATOR") or username in users):
            parser.error("Use a unique USER:ADMIN or USER:OPERATOR per account")
        users[username] = role
    if "ADMIN" not in users.values():
        parser.error("At least one account must be an administrator")

    args.directory.mkdir(mode=0o700, parents=True, exist_ok=True)
    database = args.directory / "db-password"
    if not database.exists():
        password = getpass.getpass("Existing PostgreSQL password: ") if args.existing_db else secrets.token_urlsafe(24)
        if not password:
            parser.error("The PostgreSQL password cannot be empty")
        write_secret(database, password + "\n")

    accounts = args.directory / "accounts.tsv"
    logins = args.directory / "demo-logins.txt"
    if not accounts.exists():
        if logins.exists():
            parser.error("Use a fresh --directory or move the old demo-logins.txt first")
        passwords = {name: secrets.token_urlsafe(18) for name in users}
        if args.staff is None and args.directory == Path(".secrets"):
            passwords["admin"] = "admin"
        write_secret(logins, "".join(f"{name}\t{password}\n" for name, password in passwords.items()))
        try:
            write_secret(accounts, "".join(
                account_record(name, role, passwords[name]) + "\n" for name, role in users.items()))
        except BaseException:
            logins.unlink(missing_ok=True)
            raise
    print(f"Staff logins: {logins}")


if __name__ == "__main__":
    main()
