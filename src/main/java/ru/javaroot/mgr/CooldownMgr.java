package ru.javaroot.mgr;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownMgr {
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private long cooldownTime; 

    public CooldownMgr(long cooldownTimeSeconds) {
        this.cooldownTime = cooldownTimeSeconds * 1000L;
    }

    public void applyCooldown(UUID playerId) {
        cooldowns.put(playerId, System.currentTimeMillis() + cooldownTime);
    }

    public boolean isOnCooldown(UUID playerId) {
        if (!cooldowns.containsKey(playerId)) return false;
        long cooldownUntil = cooldowns.get(playerId);
        if (System.currentTimeMillis() >= cooldownUntil) {
            cooldowns.remove(playerId);
            return false;
        }
        return true;
    }

    public long getTimeLeft(UUID playerId) {
        if (!cooldowns.containsKey(playerId)) return 0;
        long timeLeft = cooldowns.get(playerId) - System.currentTimeMillis();
        if (timeLeft <= 0) {
            cooldowns.remove(playerId);
            return 0;
        }
        return Math.max(0, timeLeft / 1000); 
    }

    public void removeCooldown(UUID playerId) {
        cooldowns.remove(playerId);
    }

    public void setCooldownTime(long cooldownTimeSeconds) {
        this.cooldownTime = cooldownTimeSeconds * 1000L;
    }

    public long getCooldownTime() {
        return cooldownTime / 1000; 
    }
}
