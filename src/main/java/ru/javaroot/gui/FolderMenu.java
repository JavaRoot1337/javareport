package ru.javaroot.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class FolderMenu extends SafeMenu {

    private static final int PER_PAGE = 45;

    private final RepSvc svc;
    private final RepNotice notice;
    private final Supplier<Msg> msgSup;
    private final Exec exec;
    private final String reportedName;
    private final int page;
    private final ReportStatus filter;

    private int totalPages = 1;
    private final Map<Integer, Integer> slotIds = new HashMap<>();
    private List<Report> snapList;

    public FolderMenu(
            RepSvc svc,
            RepNotice notice,
            Supplier<Msg> msgSup,
            Exec exec,
            String reportedName,
            int page,
            ReportStatus filter
    ) {
        this.svc = svc;
        this.notice = notice;
        this.msgSup = msgSup;
        this.exec = exec;
        this.reportedName = reportedName;
        this.page = Math.max(1, page);
        this.filter = filter;
    }

    @Override
    protected Inventory createInventory() {
        Msg msg = msgSup.get();
        this.snapList = svc.listByPlayer(reportedName, filter);
        totalPages = Math.max(1, (int) Math.ceil((double) snapList.size() / PER_PAGE));
        int cur = Math.min(page, totalPages);

        return Bukkit.createInventory(this, 54, msg.parse(msg.folderMenuTitle(), Map.of(
                "%player%", reportedName,
                "%page%", String.valueOf(cur),
                "%filter%", msg.filterName(filter)
        )));
    }

    @Override
    protected void render(Player player) {
        Msg msg = msgSup.get();
        List<Report> list = snapList != null ? snapList : svc.listByPlayer(reportedName, filter);
        snapList = null;
        totalPages = Math.max(1, (int) Math.ceil((double) list.size() / PER_PAGE));
        int cur = Math.min(page, totalPages);

        slotIds.clear();
        int start = (cur - 1) * PER_PAGE;
        int end = Math.min(start + PER_PAGE, list.size());
        for (int i = start; i < end; i++) {
            int slot = i - start;
            Report r = list.get(i);
            slotIds.put(slot, r.id());
            inv.setItem(slot, reportItem(r, msg));
        }

        ReportsMenu.addNavRow(inv, cur, totalPages, filter, msg);
    }

    @Override
    public void handleClick(InventoryClickEvent e) {
        Player p = (Player) e.getWhoClicked();
        int slot = e.getSlot();
        int cur = Math.min(page, totalPages);

        if (slot < PER_PAGE) {
            Integer reportId = slotIds.get(slot);
            if (reportId != null) {
                new ControlMenu(svc, notice, msgSup, exec, reportId, reportedName, cur, filter).open(p);
            }
            return;
        }

        switch (slot) {
            case 45 -> new ReportsMenu(svc, notice, msgSup, exec, 1, filter).open(p);
            case 46 -> {
                if (cur > 1) {
                    new FolderMenu(svc, notice, msgSup, exec, reportedName, cur - 1, filter).open(p);
                }
            }
            case 47 -> new FolderMenu(svc, notice, msgSup, exec, reportedName, 1, ReportStatus.NEW).open(p);
            case 48 -> new FolderMenu(svc, notice, msgSup, exec, reportedName, 1, ReportStatus.IN_PROGRESS).open(p);
            case 49 -> new FolderMenu(svc, notice, msgSup, exec, reportedName, 1, ReportStatus.CLOSED).open(p);
            case 50 -> new FolderMenu(svc, notice, msgSup, exec, reportedName, 1, null).open(p);
            case 51 -> {
                if (cur < totalPages) {
                    new FolderMenu(svc, notice, msgSup, exec, reportedName, cur + 1, filter).open(p);
                }
            }
            case 52 -> new FolderMenu(svc, notice, msgSup, exec, reportedName, cur, filter).open(p);
            default -> { }
        }
    }
}
