# Развёртывание

Конфигурация рассчитана на один сервер с Docker Compose версии 2.24.4 или новее. Caddy завершает HTTPS, а Tomcat и PostgreSQL доступны только внутри сети Compose. Для выдачи сертификата домен должен указывать на сервер, а входящие порты 80 и 443 — вести на Caddy.

## Секреты и первый запуск

1. Подготовь файл пароля владельца базы и файл хешей сотрудников. Пути на хосте задают `RENTAL_DB_PASSWORD_FILE` и `RENTAL_ACCOUNTS_FILE`. Скрипт `python scripts/setup_demo.py --directory .secrets/prod --staff ivan:ADMIN anna:OPERATOR` создаёт уникальные пароли и файл хешей. Передай каждому сотруднику его пароль через защищённый канал. Сохрани вне образов и репозитория файлы, необходимые для восстановления.
2. Задай `RENTAL_DOMAIN` и `RENTAL_RUNTIME_PASSWORD_FILE`. В последнем файле размести отдельный пароль роли `rental_web`.
3. Запусти базу и выполни миграции от владельца.

```powershell
docker compose -f compose.yaml -f compose.production.yaml up -d --wait db
docker compose -f compose.yaml -f compose.production.yaml run --build --rm app --migrate-only
Get-Content deploy/grant-runtime.sql -Raw | docker compose -f compose.yaml -f compose.production.yaml exec -T db psql -U tourist -d tourist_equipment -v ON_ERROR_STOP=1
docker compose -f compose.yaml -f compose.production.yaml exec db psql -U tourist -d tourist_equipment -c '\password rental_web'
```

Введи для `rental_web` пароль из файла, указанного в `RENTAL_RUNTIME_PASSWORD_FILE`. Роль может читать журнал и выполнять прикладные операции. Миграции выполняются владельцем через `app --migrate-only`.

```powershell
docker compose -f compose.yaml -f compose.production.yaml up -d --build --wait web proxy
```

## Обновление и восстановление

Перед обновлением сохрани копию `tourist_equipment`. Скрипт пишет архив в новый файл и проверяет, что PostgreSQL может прочитать его оглавление. Восстановление создаёт отдельную базу и завершает импорт одной транзакцией.

```powershell
python scripts/backup.py --production backup backups/rental-before-release.dump
python scripts/backup.py --production restore backups/rental-before-release.dump rental_restore_check
```

Проверь в восстановленной базе записи и журнал. Для регулярной эксплуатации запланируй резервные копии, хранение копий вне сервера и повторяемую проверку восстановления. Обновляй образы и зависимости через CI и сначала проверяй миграции на копии данных.

## Наблюдение

- `/health/live` проверяет доступность процесса, `/health/ready` — соединение с базой и наличие схемы аудита.
- `/health/metrics` возвращает счётчики HTTP-запросов, 4xx и 5xx в формате Prometheus. Для сбора укажи внутренний адрес `web:8080` и путь `/health/metrics`.
- `docker compose logs -f web` показывает ошибки приложения. Для оповещений используй рост 5xx и недоступность readiness. Reverse proxy закрывает служебные маршруты снаружи.
