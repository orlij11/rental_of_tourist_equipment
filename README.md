# Учёт выдачи и возврата туристического снаряжения

Учебный проект третьей аттестации. Веб-версия работает на Jakarta Servlet и JSP в Tomcat 10.1. Сайт и консоль используют Java 21, общие сервисы и PostgreSQL. Flyway обновляет схему базы.

## Запуск

Нужны Git, Python 3 и Docker Desktop с Linux-контейнерами. На Linux подойдёт Docker Engine с Compose. Если команда `python` недоступна, используй `python3`. При первом запуске Docker скачает образы и зависимости.

```powershell
git clone --branch task3 https://github.com/orlij11/rental_of_tourist_equipment.git
cd rental_of_tourist_equipment
python scripts/setup_demo.py
docker compose up --build --wait web
```

Открой [localhost:8080](http://localhost:8080) и войди под `admin` с паролем `admin`. Пароль оператора можно посмотреть командой `Get-Content .secrets/demo-logins.txt`.

| Учётная запись | Возможности |
| --- | --- |
| `operator` | Добавлять клиентов и снаряжение, оформлять выдачу и возврат, искать и фильтровать записи |
| `admin` | Все операции оператора, исправление карточек и плановых дат возврата, журнал действий |

Для старой базы при первом создании файлов в `.secrets` запусти `python scripts/setup_demo.py --existing-db` и введи действующий пароль PostgreSQL. Если файлы уже есть, скрипт использует их. При остановке контейнеров данные остаются в томе `postgres_data`.

Сайт работает на порту 8080, PostgreSQL на 5434. Если порт занят, перед запуском задай `RENTAL_WEB_PORT` или `RENTAL_DB_PORT`. Например, после `$env:RENTAL_WEB_PORT = '8081'` сайт откроется на [localhost:8081](http://localhost:8081). Логи можно открыть командой `docker compose logs -f web`.

## Что показать на защите

1. Войди под оператором. Добавь клиента с русским именем и предмет снаряжения. Найди их в списках. При повторном инвентарном номере сайт покажет ошибку.
2. Оформи выдачу. Укажи прошедшие даты выдачи и планового возврата. Предмет пропадёт из списка доступных, а выдача появится в фильтре «Просроченные».
3. Войди под администратором и поправь срок возврата. В журнале будут имя сотрудника, время, запись и новая дата.
4. Верни предмет и выполни `docker compose restart web`. Снова войди и проверь, что статус возврата сохранился. Запись также видна в консоли через `rental-list`.

Консоль запускается командой `docker compose run --build --rm app`. Команды `help` и `exit` выводят справку и завершают сеанс.

## Проверки

GitHub Actions запускает тесты на чистой базе. Они проверяют вход, права, CSRF, кириллицу, поиск телефона по цифрам, пагинацию, одновременную выдачу и возврат, устаревшие формы исправления, повторную выдачу и аудит. Отдельные шаги проверяют перезапуск PostgreSQL и восстановление копии.

<details>
<summary>Прогон на отдельной базе</summary>

Выполни команды в отдельном окне PowerShell из папки проекта. Порты 15434 и 18080 должны быть свободны.

```powershell
$env:RENTAL_DB_PORT = '15434'
$env:RENTAL_WEB_PORT = '18080'
docker compose -p rental-check up --build --wait web
python scripts/test_web.py --url http://127.0.0.1:18080
docker compose -p rental-check down
Remove-Item Env:RENTAL_DB_PORT, Env:RENTAL_WEB_PORT
```

</details>

<details>
<summary>Сборка и консоль без веб-контейнера</summary>

Для консоли нужны JDK 21 и PostgreSQL из Compose.

```powershell
docker compose up -d --wait db
$rentalDbPort = if ($env:RENTAL_DB_PORT) { $env:RENTAL_DB_PORT } else { '5434' }
$env:DB_URL = "jdbc:postgresql://127.0.0.1:${rentalDbPort}/tourist_equipment"
$env:DB_USER = 'tourist'
$env:DB_PASSWORD_FILE = (Resolve-Path .secrets/db-password).Path
.\gradlew.bat --console=plain run
```

`.\gradlew.bat war` собирает `build/libs/tourist-equipment.war`. Для запуска в Tomcat 10.1 передай настройки PostgreSQL и `RENTAL_ACCOUNTS_FILE` с путём к `.secrets/accounts.tsv`.

</details>

## Как устроен проект

| Слой | Ответственность |
| --- | --- |
| Servlet, Filter, JSP | Маршруты, формы, сессия, проверка ролей, HTML и HTTP-статусы |
| Сервисы и валидаторы | Правила добавления, выдачи, исправления и возврата. Ими пользуется и консоль |
| JDBC-репозитории | SQL с параметрами, транзакции и блокировки PostgreSQL |
| Flyway | Версии схемы и триггеры журнала действий |

GET показывает страницу. POST сохраняет изменения и при успехе отвечает `303 See Other`. Ошибка ввода даёт `400`, отказ в доступе `403`, отсутствующая запись `404`, конфликт `409`.

PostgreSQL защищает от двойной выдачи блокировкой строки предмета и частичным уникальным индексом. При исправлении сервер под блокировкой сверяет форму с записью в базе. При конфликте он возвращает `409` со ссылкой на актуальную форму. Изменение и запись аудита проходят в одной транзакции. При правке срока журнал хранит старую и новую даты. Аудит начинается с миграции V3.

См. [развёртывание с HTTPS, резервные копии и метрики](deploy/README.md).
