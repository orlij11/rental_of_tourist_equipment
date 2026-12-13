# Развёртывание

Нужен сервер с Docker Compose 2.24.4 или новее. Чтобы Caddy получил сертификат, направь домен на сервер и открой для Caddy порты 80 и 443. Caddy обслуживает HTTPS. Tomcat и PostgreSQL работают внутри сети Compose.

## Первый запуск

1. Создай файлы командой `python scripts/setup_demo.py --directory .secrets/prod --staff ivan:ADMIN anna:OPERATOR`. Укажи путь к `.secrets/prod/db-password` в `RENTAL_DB_PASSWORD_FILE`, а путь к `.secrets/prod/accounts.tsv` с хешами паролей в `RENTAL_ACCOUNTS_FILE`. Пароли лежат в `.secrets/prod/demo-logins.txt`. Передай их сотрудникам по защищённому каналу. Файлы для восстановления храни отдельно от репозитория и образов.
2. Укажи домен в `RENTAL_DOMAIN`. Запиши отдельный пароль для `rental_web` в файл по пути `RENTAL_RUNTIME_PASSWORD_FILE`.
3. Подними базу, запусти миграции и выдай права роли.

```powershell
docker compose -f compose.yaml -f compose.production.yaml up -d --wait db
docker compose -f compose.yaml -f compose.production.yaml run --build --rm app --migrate-only
Get-Content deploy/grant-runtime.sql -Raw | docker compose -f compose.yaml -f compose.production.yaml exec -T db psql -U tourist -d tourist_equipment -v ON_ERROR_STOP=1
docker compose -f compose.yaml -f compose.production.yaml exec db psql -U tourist -d tourist_equipment -c '\password rental_web'
```

Введи для `rental_web` пароль из файла `RENTAL_RUNTIME_PASSWORD_FILE`. Эта роль работает с записями проката и читает журнал. Миграции запускает владелец базы через `app --migrate-only`.

```powershell
docker compose -f compose.yaml -f compose.production.yaml up -d --build --wait web proxy
```

## Резервные копии

Перед обновлением сохрани копию `tourist_equipment`. Скрипт пишет архив в новый файл и проверяет его оглавление. Восстановление идёт одной транзакцией в отдельную базу.

```powershell
python scripts/backup.py --production backup backups/rental-before-release.dump
python scripts/backup.py --production restore backups/rental-before-release.dump rental_restore_check
```

Проверь записи и журнал в восстановленной базе. Храни копии вне сервера, регулярно проверяй восстановление и прогоняй миграции на копии данных. Образы и зависимости обновляй через CI.

## Логи и метрики

`docker compose logs -f web` показывает ошибки. `/health/live` проверяет процесс, `/health/ready` проверяет базу и таблицу аудита. Счётчики запросов и ответов 4xx/5xx в формате Prometheus доступны в сети Compose по адресу `web:8080/health/metrics`. Caddy закрывает служебные адреса снаружи. Для оповещений отслеживай недоступность `/health/ready` и рост 5xx.
