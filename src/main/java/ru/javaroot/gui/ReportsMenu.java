package ru.javaroot.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ReportsMenu extends SafeMenu {

    private static final int PER_PAGE = 45;

    private final RepSvc svc;
    private final RepNotice notice;
    private final Supplier<Msg> msgSup;
    private final Exec exec;
    private final int page;
    private final ReportStatus filter;

    private int totalPages = 1;
    private final Map<Integer, Entry> slots = new HashMap<>();
    private List<Entry> snapEntries;

    public ReportsMenu(RepSvc svc, RepNotice notice, Supplier<Msg> msgSup, Exec exec, int page, ReportStatus filter) {
        this.svc = svc;
        this.notice = notice;
        this.msgSup = msgSup;
        this.exec = exec;
        this.page = Math.max(1, page);
        this.filter = filter;
    }

    @Override
    protected Inventory createInventory() {
        Msg msg = msgSup.get();
        this.snapEntries = buildEntries();
        totalPages = Math.max(1, (int) Math.ceil((double) snapEntries.size() / PER_PAGE));
        int cur = Math.min(page, totalPages);

        return Bukkit.createInventory(this, 54, msg.parse(msg.mainMenuTitle(), Map.of(
                "%page%", String.valueOf(cur),
                "%total_pages%", String.valueOf(totalPages),
                "%filter%", msg.filterName(filter)
        )));
    }

    @Override
    protected void render(Player player) {
        Msg msg = msgSup.get();
        List<Entry> entries = snapEntries != null ? snapEntries : buildEntries();
        snapEntries = null;
        totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / PER_PAGE));
        int cur = Math.min(page, totalPages);

        slots.clear();
        int start = (cur - 1) * PER_PAGE;
        int end = Math.min(start + PER_PAGE, entries.size());
        for (int i = start; i < end; i++) {
            int slot = i - start;
            Entry entry = entries.get(i);
            slots.put(slot, entry);
            inv.setItem(slot, entry.folderName != null
                    ? folderItem(entry.folderName, entry.group, msg)
                    : reportItem(entry.single, msg));
        }

        addNavRow(inv, cur, totalPages, filter, msg);
    }

    @Override
    public void handleClick(InventoryClickEvent e) {
        Player p = (Player) e.getWhoClicked();
        int slot = e.getSlot();
        int cur = Math.min(page, totalPages);

        if (slot < PER_PAGE) {
            Entry entry = slots.get(slot);
            if (entry == null) {
                return;
            }
            if (entry.folderName != null) {
                new FolderMenu(svc, notice, msgSup, exec, entry.folderName, 1, filter).open(p);
            } else {
                new ControlMenu(svc, notice, msgSup, exec, entry.single.id(), null, cur, filter).open(p);
            }
            return;
        }

        switch (slot) {
            case 45 -> p.closeInventory();
            case 46 -> {
                if (cur > 1) {
                    new ReportsMenu(svc, notice, msgSup, exec, cur - 1, filter).open(p);
                }
            }
            case 47 -> new ReportsMenu(svc, notice, msgSup, exec, 1, ReportStatus.NEW).open(p);
            case 48 -> new ReportsMenu(svc, notice, msgSup, exec, 1, ReportStatus.IN_PROGRESS).open(p);
            case 49 -> new ReportsMenu(svc, notice, msgSup, exec, 1, ReportStatus.CLOSED).open(p);
            case 50 -> new ReportsMenu(svc, notice, msgSup, exec, 1, null).open(p);
            case 51 -> {
                if (cur < totalPages) {
                    new ReportsMenu(svc, notice, msgSup, exec, cur + 1, filter).open(p);
                }
            }
            case 52 -> new ReportsMenu(svc, notice, msgSup, exec, cur, filter).open(p);
            default -> { }
        }
    }

    private List<Entry> buildEntries() {
        List<Report> list = svc.list(filter);
        Map<String, List<Report>> grouped = new LinkedHashMap<>();
        for (Report r : list) {
            grouped.computeIfAbsent(r.reportedName(), k -> new ArrayList<>()).add(r);
        }

        List<Entry> out = new ArrayList<>(grouped.size());
        for (Map.Entry<String, List<Report>> e : grouped.entrySet()) {
            List<Report> group = e.getValue();
            if (group.size() > 1) {
                out.add(new Entry(e.getKey(), group, null));
            } else {
                out.add(new Entry(null, null, group.get(0)));
            }
        }
        return out;
    }

    private static ItemStack folderItem(String reportedName, List<Report> group, Msg msg) {
        int newCnt = 0;
        int progCnt = 0;
        int closedCnt = 0;
        for (Report r : group) {
            switch (r.status()) {
                case NEW -> newCnt++;
                case IN_PROGRESS -> progCnt++;
                case CLOSED -> closedCnt++;
            }
        }
        Map<String, String> vars = Map.of(
                "%player%", reportedName,
                "%count%", String.valueOf(group.size()),
                "%new_count%", String.valueOf(newCnt),
                "%progress_count%", String.valueOf(progCnt),
                "%closed_count%", String.valueOf(closedCnt)
        );
        return makeItem(
                msg.folderMat(),
                msg.itemName(msg.folderItemName(), vars),
                msg.itemLore(msg.folderLore(), vars, Map.of())
        );
    }

    static void addNavRow(Inventory inv, int cur, int totalPages, ReportStatus filter, Msg msg) {
        inv.setItem(45, makeItem(Material.ARROW, msg.itemName(msg.btnBack(), Map.of()), List.of()));
        if (cur > 1) {
            inv.setItem(46, makeItem(Material.PAPER, msg.itemName(msg.btnPrev(), Map.of("%page%", String.valueOf(cur - 1))), List.of()));
        }
        inv.setItem(47, makeItem(Material.REDSTONE, msg.itemName(msg.filterTitle(ReportStatus.NEW, filter == ReportStatus.NEW), Map.of()), List.of()));
        inv.setItem(48, makeItem(Material.GLOWSTONE_DUST, msg.itemName(msg.filterTitle(ReportStatus.IN_PROGRESS, filter == ReportStatus.IN_PROGRESS), Map.of()), List.of()));
        inv.setItem(49, makeItem(Material.LIME_DYE, msg.itemName(msg.filterTitle(ReportStatus.CLOSED, filter == ReportStatus.CLOSED), Map.of()), List.of()));
        inv.setItem(50, makeItem(Material.EMERALD, msg.itemName(msg.filterTitle(null, filter == null), Map.of()), List.of()));
        if (cur < totalPages) {
            inv.setItem(51, makeItem(Material.PAPER, msg.itemName(msg.btnNext(), Map.of("%page%", String.valueOf(cur + 1))), List.of()));
        }
        inv.setItem(52, makeItem(Material.COMPASS, msg.itemName(msg.btnRefresh(), Map.of()), List.of()));
    }

    private record Entry(String folderName, List<Report> group, Report single) {
    }
}
