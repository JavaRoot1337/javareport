package ru.javaroot.rep;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Cooldowns {

    private final Map<UUID, Long> until = new ConcurrentHashMap<>();

    public void mark(UUID id, int seconds) {
        if (seconds <= 0) {
            until.remove(id);
            return;
        }
        until.put(id, System.currentTimeMillis() + seconds * 1000L);
    }

    public long remainingSec(UUID id) {
        Long end = until.get(id);
        if (end == null) {
            return 0L;
        }
        long diff = end - System.currentTimeMillis();
        if (diff <= 0L) {
            until.remove(id, end);
            return 0L;
        }
        return (diff + 999L) / 1000L;
    }

    public void clear(UUID id) {
        until.remove(id);
    }

    public void pruneExpired() {
        long now = System.currentTimeMillis();
        until.entrySet().removeIf(e -> e.getValue() <= now);
    }
}
