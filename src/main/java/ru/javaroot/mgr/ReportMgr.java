package ru.javaroot.mgr;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.cfg.CfgMgr;
import ru.javaroot.db.Report;
import ru.javaroot.db.ReportStatus;

public class ReportMgr {
    private final ReportsPlugin plugin;
    private final List<Report> reports;
    private int nextId;

    public ReportMgr(ReportsPlugin plugin) {
        this.plugin = plugin;
        this.reports = new ArrayList<>();
        this.nextId = 1;
    }

    public void loadReports() {
        plugin.getDbMgr().loadAllReports(loadedReports -> {
            reports.clear();
            reports.addAll(loadedReports);
            for (Report r : reports) {
                if (r.getId() >= nextId) nextId = r.getId() + 1;
            }
        });
    }

    public void addReport(Report report) {
        reports.add(report);
        plugin.getDbMgr().saveReport(report);
    }

    public List<Report> getReports() {
        List<Report> sorted = new ArrayList<>(reports);
        sorted.sort((r1, r2) -> {
            boolean c1 = "Консоль".equals(r1.getReporterName());
            boolean c2 = "Консоль".equals(r2.getReporterName());
            if (c1 && !c2) return -1;
            if (!c1 && c2) return 1;
            return Integer.compare(r2.getId(), r1.getId());
        });
        return sorted;
    }

    public List<Report> getReportsByStatus(ReportStatus status) {
        List<Report> filtered = new ArrayList<>();
        for (Report r : reports) if (r.getStatus() == status) filtered.add(r);
        return filtered;
    }

    public List<Report> getReportsByPlayer(UUID playerId) {
        List<Report> list = new ArrayList<>();
        for (Report r : reports) if (r.getReportedId().equals(playerId)) list.add(r);
        return list;
    }

    public void updateReportStatus(int id, ReportStatus newStatus, UUID resolverId, String resolverName) {
        for (Report r : reports) {
            if (r.getId() == id) {
                ReportStatus old = r.getStatus();
                r.setStatus(newStatus);
                r.setResolverId(resolverId);
                r.setResolverName(resolverName);
                
                plugin.getDbMgr().updateReport(r);
                sendNotificationToReporter(r, old, newStatus, resolverName);
                break;
            }
        }
    }

    private void sendNotificationToReporter(Report report, ReportStatus oldStatus, ReportStatus newStatus, String resolverName) {
        CfgMgr cfg = plugin.getCfgMgr();
        if (!cfg.areNotificationsEnabled()) return;
        
        Player p = Bukkit.getPlayer(report.getReporterId());
        if (p == null || !p.isOnline()) return;

        String msg = "";
        if (newStatus == ReportStatus.IN_PROGRESS) msg = cfg.getNotificationInProgressMessage();
        else if (newStatus == ReportStatus.CLOSED) msg = cfg.getNotificationClosedMessage();
        
        if (!msg.isEmpty()) {
            p.sendMessage(msg.replace("%report_id%", String.valueOf(report.getId())).replace("%moderator%", resolverName));
        }
    }

    public void deleteReport(int id) {
        Report toDel = getReportById(id);
        if (toDel != null) {
            reports.remove(toDel);
            plugin.getDbMgr().deleteReport(id);
            sendDeletionNotificationToReporter(toDel);
        }
    }

    private void sendDeletionNotificationToReporter(Report report) {
        CfgMgr cfg = plugin.getCfgMgr();
        if (!cfg.areNotificationsEnabled()) return;
        
        Player p = Bukkit.getPlayer(report.getReporterId());
        if (p == null || !p.isOnline()) return;

        String msg = cfg.getNotificationDeletedMessage()
            .replace("%report_id%", String.valueOf(report.getId()))
            .replace("%moderator%", report.getResolverName() != null ? report.getResolverName() : "Неизвестно");
        p.sendMessage(msg);
    }

    public int getNextId() { return nextId++; }

    public void clearOldReports(int days) {
        long thresh = System.currentTimeMillis() - (days * 86400000L);
        reports.removeIf(r -> r.getDate().getTime() < thresh && r.getStatus() == ReportStatus.CLOSED);
        plugin.getDbMgr().clearOldReports(thresh);
    }

    public Report getReportById(int id) {
        for (Report r : reports) if (r.getId() == id) return r;
        return null;
    }

    public int getTotalReportsCount() { return reports.size(); }

    public int getReportsCountByStatus(ReportStatus status) {
        int c = 0;
        for (Report r : reports) if (r.getStatus() == status) c++;
        return c;
    }
}
