# JavaReports

Player report system with SQLite storage and GUI moderation for Paper and Folia 1.21-26.4.

## Requirements

- Paper or Folia `1.21` - `26.4`
- Java `21+`

## Commands

| Command | Aliases | Permission | Description |
| --- | --- | --- | --- |
| `/report <player> <reason>` | `/rep` | `reports.use` | Send a report |
| `/reports [reload]` | `/reps` | `reports.view`, `reports.admin` | Open reports GUI or reload configs |
| `/reportsystem <player> <reason>` | - | `reports.system` | Create a system/console report |
| `/reportstats <moderator>` | - | `reports.stats` | View moderator statistics |

## Permissions

- `reports.use` (default: `true`) - submit reports
- `reports.view` (default: `op`) - open reports GUI and receive live alerts
- `reports.manage` (default: `op`) - change report status and delete reports
- `reports.teleport` (default: `op`) - teleport to reporter, target, or report location
- `reports.system` (default: `op`) - submit console reports
- `reports.stats` (default: `op`) - view moderator stats
- `reports.admin` (default: `op`) - reload `config.yml` and `message.yml`

## Build

```bash
./gradlew check build
```

Output jar: `build/libs/JavaReports-<version>.jar`

[Русская документация](READMERU.md)
