package ru.javaroot.rep;

import ru.javaroot.db.RepRepo;
import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RepSvc {

    public static final UUID CONSOLE_ID = new UUID(0L, 0L);
    public static final String CONSOLE_NAME = "Консоль";

    private static final Comparator<Report> ORDER = (a, b) -> {
        boolean ca = CONSOLE_ID.equals(a.reporterId());
        boolean cb = CONSOLE_ID.equals(b.reporterId());
        if (ca != cb) {
            return ca ? -1 : 1;
        }
        return Integer.compare(b.id(), a.id());
    };

    private final RepRepo repo;
    private final Cooldowns cooldowns;
    private final Logger log;
    private final Map<Integer, Report> byId = new ConcurrentHashMap<>();

    public RepSvc(RepRepo repo, Cooldowns cooldowns, Logger log) {
        this.repo = repo;
        this.cooldowns = cooldowns;
        this.log = log;
    }

    public void loadSync() throws SQLException {
        List<Report> loaded = repo.loadAllSync();
        byId.clear();
        for (Report r : loaded) {
            byId.put(r.id(), r);
        }
    }

    public CompletableFuture<Report> create(
            UUID reporterId,
            String reporterName,
            UUID reportedId,
            String reportedName,
            String reason,
            String world,
            double x,
            double y,
            double z,
            boolean hasLoc
    ) {
        Report draft = Report.draft(
                reporterId,
                reporterName,
                reportedId,
                reportedName,
                reason,
                System.currentTimeMillis(),
                world,
                x,
                y,
                z,
                hasLoc
        );
        return repo.insert(draft).thenApply(saved -> {
            byId.put(saved.id(), saved);
            return saved;
        }).whenComplete((r, ex) -> {
            if (ex != null && log != null) {
                log.log(Level.WARNING, "Не удалось сохранить репорт в БД", ex);
            }
        });
    }

    public CompletableFuture<Report> updateStatus(int id, ReportStatus status, UUID modId, String modName) {
        Report cur = byId.get(id);
        if (cur == null) {
            return CompletableFuture.completedFuture(null);
        }
        long now = System.currentTimeMillis();
        Report updated = cur.withStatus(status, modId, modName, now);
        return repo.updateStatus(id, status, modId, modName, now)
                .thenApply(v -> byId.replace(id, cur, updated) ? updated : null)
                .whenComplete((r, ex) -> {
                    if (ex != null && log != null) {
                        log.log(Level.WARNING, "Не удалось обновить статус репорта #" + id, ex);
                    }
                });
    }

    public CompletableFuture<Report> delete(int id) {
        Report existing = byId.get(id);
        if (existing == null) {
            return CompletableFuture.completedFuture(null);
        }
        return repo.delete(id)
                .thenApply(v -> byId.remove(id, existing) ? existing : null)
                .whenComplete((r, ex) -> {
                    if (ex != null && log != null) {
                        log.log(Level.WARNING, "Не удалось удалить репорт #" + id, ex);
                    }
                });
    }

    public void cleanupOld(int retentionDays) {
        cooldowns.pruneExpired();
        if (retentionDays <= 0) {
            return;
        }
        long threshold = System.currentTimeMillis() - (retentionDays * 86_400_000L);
        byId.entrySet().removeIf(e -> {
            Report r = e.getValue();
            return r.status() == ReportStatus.CLOSED && r.createdAt() < threshold;
        });
        repo.deleteOldClosed(threshold).exceptionally(ex -> {
            if (log != null) {
                log.log(Level.WARNING, "Не удалось очистить старые репорты", ex);
            }
            return 0;
        });
    }

    public Report find(int id) {
        return byId.get(id);
    }

    public List<Report> list(ReportStatus filter) {
        List<Report> out = new ArrayList<>();
        for (Report r : byId.values()) {
            if (filter == null || r.status() == filter) {
                out.add(r);
            }
        }
        out.sort(ORDER);
        return out;
    }

    public List<Report> listByPlayer(String reportedName, ReportStatus filter) {
        List<Report> out = new ArrayList<>();
        for (Report r : byId.values()) {
            if (r.reportedName().equalsIgnoreCase(reportedName) && (filter == null || r.status() == filter)) {
                out.add(r);
            }
        }
        out.sort(ORDER);
        return out;
    }

    public UUID findKnownModId(String modName) {
        if (modName == null || modName.isBlank()) {
            return null;
        }
        for (Report r : byId.values()) {
            if (r.resolverId() != null && r.resolverName() != null && r.resolverName().equalsIgnoreCase(modName)) {
                return r.resolverId();
            }
        }
        return null;
    }

    public List<String> knownModerators() {
        List<String> names = new ArrayList<>();
        for (Report r : byId.values()) {
            String name = r.resolverName();
            if (name != null && !name.isBlank() && !containsIgnoreCase(names, name)) {
                names.add(name);
            }
        }
        return names;
    }

    public ModStats stats(UUID modId, int days) {
        long threshold = days <= 0 ? 0L : System.currentTimeMillis() - (days * 86_400_000L);
        int closed = 0;
        int inProgress = 0;
        long lastAction = 0L;

        for (Report r : byId.values()) {
            if (!modId.equals(r.resolverId())) {
                continue;
            }
            long actionTime = r.resolvedAt() > 0L ? r.resolvedAt() : r.createdAt();
            if (days > 0 && actionTime < threshold) {
                continue;
            }
            if (r.status() == ReportStatus.CLOSED) {
                closed++;
            } else if (r.status() == ReportStatus.IN_PROGRESS) {
                inProgress++;
            }
            if (actionTime > lastAction) {
                lastAction = actionTime;
            }
        }
        return new ModStats(closed, inProgress, lastAction);
    }

    public Cooldowns cooldowns() {
        return cooldowns;
    }

    private static boolean containsIgnoreCase(List<String> list, String target) {
        for (String item : list) {
            if (item.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    public record ModStats(int closed, int inProgress, long lastActionAt) {
        public int total() {
            return closed + inProgress;
        }
    }
}
