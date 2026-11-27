# JavaReports

Система репортов игроков с хранением в SQLite и GUI-модерацией для Paper и Folia 1.21-26.4.

## Требования

- Paper или Folia `1.21` - `26.4`
- Java `21+`

## Команды

| Команда | Алиасы | Право | Описание |
| --- | --- | --- | --- |
| `/report <игрок> <причина>` | `/rep` | `reports.use` | Отправить репорт на игрока |
| `/reports [reload]` | `/reps` | `reports.view`, `reports.admin` | Открыть меню репортов или перезагрузить конфиг |
| `/reportsystem <игрок> <причина>` | - | `reports.system` | Создать системный репорт из консоли |
| `/reportstats <модератор>` | - | `reports.stats` | Статистика работы модератора |

## Права

- `reports.use` (по умолчанию: `true`) - отправка репортов
- `reports.view` (по умолчанию: `op`) - меню репортов и уведомления о новых репортах
- `reports.manage` (по умолчанию: `op`) - смена статуса и удаление репортов
- `reports.teleport` (по умолчанию: `op`) - телепортация к игрокам и месту репорта
- `reports.system` (по умолчанию: `op`) - отправка системных репортов
- `reports.stats` (по умолчанию: `op`) - просмотр статистики модераторов
- `reports.admin` (по умолчанию: `op`) - перезагрузка `config.yml` и `message.yml`

## Сборка

```bash
./gradlew check build
```

Готовый файл: `build/libs/JavaReports-<version>.jar`

[English documentation](README.md)
