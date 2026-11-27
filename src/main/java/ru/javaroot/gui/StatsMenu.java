package ru.javaroot.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.cfg.Msg;
import ru.javaroot.rep.RepSvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class StatsMenu extends SafeMenu {

    private final RepSvc svc;
    private final Supplier<Msg> msgSup;
    private final UUID modId;
    private final String modName;
    private String period;

    public StatsMenu(RepSvc svc, Supplier<Msg> msgSup, UUID modId, String modName, String period) {
        this.svc = svc;
        this.msgSup = msgSup;
        this.modId = modId;
        this.modName = modName;
        this.period = period;
    }

    @Override
    protected Inventory createInventory() {
        Msg msg = msgSup.get();
        return Bukkit.createInventory(this, 27, msg.parse(msg.statsTitle(), Map.of(
                "%moderator_name%", modName,
                "%period%", msg.periodFormat(period)
        )));
    }

    @Override
    protected void render(Player player) {
        Msg msg = msgSup.get();
        int infoSlot = msg.statsSlot();
        inv.setItem(infoSlot, buildInfoItem(msg));

        ItemStack filler = makeItem(msg.statsBgMat(), msg.itemName(msg.statsBgName(), Map.of()), List.of());
        int bgSlot = msg.statsBgSlot();
        if (bgSlot == -1) {
            for (int i = 0; i < 27; i++) {
                if (i != infoSlot) {
                    inv.setItem(i, filler);
                }
            }
        } else if (bgSlot >= 0 && bgSlot < 27 && bgSlot != infoSlot) {
            inv.setItem(bgSlot, filler);
        }
    }

    @Override
    public void handleClick(InventoryClickEvent e) {
        Msg msg = msgSup.get();
        if (e.getSlot() != msg.statsSlot() || !e.getClick().isLeftClick()) {
            return;
        }
        period = nextPeriod(period);
        inv.setItem(msg.statsSlot(), buildInfoItem(msg));
    }

    private ItemStack buildInfoItem(Msg msg) {
        RepSvc.ModStats stats = svc.stats(modId, msg.periodDays(period));
        String lastStr = stats.lastActionAt() > 0L
                ? DATE_FMT.format(Instant.ofEpochMilli(stats.lastActionAt()))
                : msg.unknownValue();
        String periodName = switch (period) {
            case "day" -> msg.periodDayName();
            case "week" -> msg.periodWeekName();
            case "month" -> msg.periodMonthName();
            default -> msg.periodAllName();
        };

        Map<String, String> vars = Map.of(
                "%moderator_name%", modName,
                "%closed_reports%", String.valueOf(stats.closed()),
                "%in_progress_reports%", String.valueOf(stats.inProgress()),
                "%total_reports%", String.valueOf(stats.total()),
                "%last_interaction%", lastStr,
                "%period%", msg.periodFormat(period),
                "%period_name%", periodName
        );
        return makeItem(
                msg.statsMat(),
                msg.itemName(msg.statsItemName(), vars),
                msg.itemLore(msg.statsLore(), vars, Map.of())
        );
    }

    private static String nextPeriod(String cur) {
        return switch (cur) {
            case "all_time" -> "day";
            case "day" -> "week";
            case "week" -> "month";
            default -> "all_time";
        };
    }
}
