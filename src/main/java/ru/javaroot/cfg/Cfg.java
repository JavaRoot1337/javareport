package ru.javaroot.cfg;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import ru.javaroot.cfg.mig.CfgMig;

import java.io.File;
import java.util.List;
import java.util.Set;

public record Cfg(
        int cooldownSec,
        int maxReasonLen,
        boolean allowSelf,
        int retentionDays,
        int cleanupIntervalMin,
        String dbFile,
        List<String> suggestReasons
) {

    public static Cfg load(Plugin plug) {
        CfgMig.ensureUpdated(plug, "config.yml", Set.of());
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plug.getDataFolder(), "config.yml"));
        return fromYaml(yaml);
    }

    public static Cfg fromYaml(YamlConfiguration yaml) {
        int cooldownSec = Math.max(0, yaml.getInt("reports.cooldown_time", 300));
        int maxReasonLen = Math.max(10, yaml.getInt("reports.max_reason_length", 100));
        boolean allowSelf = yaml.getBoolean("reports.allow_self_reporting", false);
        int retentionDays = Math.max(0, yaml.getInt("reports.retention_days", 30));
        int cleanupIntervalMin = Math.max(5, yaml.getInt("reports.cleanup_interval_min", 60));
        String dbFile = yaml.getString("storage.file", "database.db");
        if (dbFile == null || dbFile.isBlank()) {
            dbFile = "database.db";
        }
        List<String> reasons = yaml.getStringList("reports.suggest_reasons");
        if (reasons.isEmpty()) {
            reasons = List.of("чит", "гриф", "оск", "прочее");
        }
        return new Cfg(
                cooldownSec,
                maxReasonLen,
                allowSelf,
                retentionDays,
                cleanupIntervalMin,
                dbFile,
                List.copyOf(reasons)
        );
    }
}
