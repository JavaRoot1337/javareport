JavaReports 26.2.1 - Legacy Palette, Async Reload & Folia Hardening (Paper & Folia)

[+] Switched Hex color rendering cleanly from MiniMessage to LegacyComponentSerializer while keeping numeric report IDs safe from hex matching.
[+] Moved /reports reload YAML loading off the command thread, normalized smallcaps for console senders, and added SafeMenu closing on disable.
[+] Added retired callbacks, permission checks inside EntityScheduler in RepNotice, single-flight action locks in ControlMenu, and menu snapshot caching.
[+] Hardened Db shutdown rejection handling, RepRepo UUID parsing, atomic cache transitions in RepSvc, and expired Cooldowns pruning.
[/] Updated message.yml palette to ampersand hex and fixed fallback typo in Msg.
[+] ver - 1.21 - 26.4 (Paper / Folia, Java 21+)
