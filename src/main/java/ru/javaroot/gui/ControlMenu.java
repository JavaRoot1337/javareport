package ru.javaroot.gui;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public final class ControlMenu extends SafeMenu {

    public static final String PERM_MANAGE = "reports.manage";
    public static final String PERM_TP = "reports.teleport";

    private final RepSvc svc;
    private final RepNotice notice;
    private final Supplier<Msg> msgSup;
    private final Exec exec;
    private final int reportId;
    private final String fromFolder;
    private final int fromPage;
    private final ReportStatus fromFilter;
    private final AtomicBoolean busy = new AtomicBoolean(false);

    public ControlMenu(
            RepSvc svc,
            RepNotice notice,
            Supplier<Msg> msgSup,
            Exec exec,
            int reportId,
            String fromFolder,
            int fromPage,
            ReportStatus fromFilter
    ) {
        this.svc = svc;
        this.notice = notice;
        this.msgSup = msgSup;
        this.exec = exec;
        this.reportId = reportId;
        this.fromFolder = fromFolder;
        this.fromPage = fromPage;
        this.fromFilter = fromFilter;
    }

    @Override
    protected Inventory createInventory() {
        Msg msg = msgSup.get();
        return Bukkit.createInventory(this, 27, msg.parse(
                msg.controlMenuTitle(),
                Map.of("%report_id%", String.valueOf(reportId))
        ));
    }

    @Override
    protected void render(Player player) {
        Msg msg = msgSup.get();
        Report report = svc.find(reportId);
        if (report == null) {
            return;
        }

        inv.setItem(4, reportItem(report, msg));
        inv.setItem(11, makeItem(Material.GLOWSTONE_DUST, msg.itemName(msg.actProgress(), Map.of()), List.of()));
        inv.setItem(13, makeItem(Material.LIME_DYE, msg.itemName(msg.actClosed(), Map.of()), List.of()));
        inv.setItem(15, makeItem(Material.REDSTONE, msg.itemName(msg.actDelete(), Map.of()), List.of()));

        if (!RepSvc.CONSOLE_ID.equals(report.reporterId())) {
            inv.setItem(19, makeItem(Material.ENDER_PEARL, msg.itemName(msg.actTpReporter(), Map.of()), List.of()));
        }
        inv.setItem(21, makeItem(Material.ENDER_EYE, msg.itemName(msg.actTpReported(), Map.of()), List.of()));
        if (report.hasLoc()) {
            inv.setItem(23, makeItem(Material.COMPASS, msg.itemName(msg.actTpLocation(), Map.of()), List.of()));
        }
        inv.setItem(26, makeItem(Material.ARROW, msg.itemName(msg.actBackToList(), Map.of()), List.of()));
    }

    @Override
    public void handleClick(InventoryClickEvent e) {
        Player p = (Player) e.getWhoClicked();
        Msg msg = msgSup.get();
        Report report = svc.find(reportId);
        if (report == null) {
            msg.send(p, msg.reportNotFound(), Map.of("%report_id%", String.valueOf(reportId)));
            returnToList(p);
            return;
        }

        switch (e.getSlot()) {
            case 11 -> changeStatus(p, ReportStatus.IN_PROGRESS, msg);
            case 13 -> changeStatus(p, ReportStatus.CLOSED, msg);
            case 15 -> deleteReport(p, msg);
            case 19 -> {
                if (!RepSvc.CONSOLE_ID.equals(report.reporterId())) {
                    teleportToPlayer(p, report.reporterId(), report.reporterName(), msg);
                }
            }
            case 21 -> teleportToPlayer(p, report.reportedId(), report.reportedName(), msg);
            case 23 -> teleportToLocation(p, report, msg);
            case 26 -> returnToList(p);
            default -> { }
        }
    }

    private void changeStatus(Player p, ReportStatus status, Msg msg) {
        if (!p.hasPermission(PERM_MANAGE)) {
            msg.send(p, msg.noPerm());
            return;
        }
        if (!busy.compareAndSet(false, true)) {
            return;
        }
        String modName = p.getName();
        svc.updateStatus(reportId, status, p.getUniqueId(), modName).thenAccept(updated -> {
            if (updated == null) {
                busy.set(false);
                exec.runEntity(p, () -> msg.send(p, msg.reportNotFound(), Map.of("%report_id%", String.valueOf(reportId))));
                return;
            }
            notice.notifyStatus(updated, status, modName);
            exec.runEntity(p, () -> {
                busy.set(false);
                String tpl = status == ReportStatus.IN_PROGRESS ? msg.markedProgress() : msg.markedClosed();
                msg.send(p, tpl, Map.of("%report_id%", String.valueOf(reportId)));
                returnToList(p);
            });
        }).exceptionally(ex -> {
            busy.set(false);
            exec.runEntity(p, () -> msg.send(p, msg.processingError()));
            return null;
        });
    }

    private void deleteReport(Player p, Msg msg) {
        if (!p.hasPermission(PERM_MANAGE)) {
            msg.send(p, msg.noPerm());
            return;
        }
        if (!busy.compareAndSet(false, true)) {
            return;
        }
        String modName = p.getName();
        svc.delete(reportId).thenAccept(removed -> {
            if (removed == null) {
                busy.set(false);
                exec.runEntity(p, () -> msg.send(p, msg.reportNotFound(), Map.of("%report_id%", String.valueOf(reportId))));
                return;
            }
            notice.notifyDeleted(removed, modName);
            exec.runEntity(p, () -> {
                busy.set(false);
                msg.send(p, msg.reportDeleted(), Map.of("%report_id%", String.valueOf(reportId)));
                returnToList(p);
            });
        }).exceptionally(ex -> {
            busy.set(false);
            exec.runEntity(p, () -> msg.send(p, msg.processingError()));
            return null;
        });
    }

    private void teleportToPlayer(Player p, UUID targetId, String targetName, Msg msg) {
        if (!p.hasPermission(PERM_TP)) {
            msg.send(p, msg.noPerm());
            return;
        }
        Player target = Bukkit.getPlayer(targetId);
        if (target == null || !target.isOnline()) {
            msg.send(p, msg.tpOffline(), Map.of("%player%", targetName));
            return;
        }
        p.closeInventory();
        Runnable notifyOffline = () -> exec.runEntity(p, () -> {
            if (p.isOnline()) {
                msg.send(p, msg.tpOffline(), Map.of("%player%", targetName));
            }
        });
        exec.runEntity(target, () -> {
            if (!target.isOnline()) {
                notifyOffline.run();
                return;
            }
            Location dst = target.getLocation();
            exec.runEntity(p, () -> p.teleportAsync(dst).thenAccept(ok -> {
                if (ok) {
                    exec.runEntity(p, () -> msg.send(p, msg.tpDone()));
                }
            }));
        }, notifyOffline);
    }

    private void teleportToLocation(Player p, Report r, Msg msg) {
        if (!p.hasPermission(PERM_TP)) {
            msg.send(p, msg.noPerm());
            return;
        }
        if (!r.hasLoc() || r.world() == null) {
            msg.send(p, msg.tpNoLoc());
            return;
        }
        World w = Bukkit.getWorld(r.world());
        if (w == null) {
            msg.send(p, msg.tpNoLoc());
            return;
        }
        Location dst = new Location(w, r.x(), r.y(), r.z());
        p.closeInventory();
        p.teleportAsync(dst).thenAccept(ok -> {
            if (ok) {
                exec.runEntity(p, () -> msg.send(p, msg.tpDone()));
            }
        });
    }

    private void returnToList(Player p) {
        if (fromFolder != null) {
            new FolderMenu(svc, notice, msgSup, exec, fromFolder, fromPage, fromFilter).open(p);
        } else {
            new ReportsMenu(svc, notice, msgSup, exec, fromPage, fromFilter).open(p);
        }
    }
}
