package ru.javaroot.cmd;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.cfg.CfgMgr;
import ru.javaroot.db.Report;
import ru.javaroot.db.ReportStatus;

public class ReportStatsCmd implements CommandExecutor, TabCompleter {
    private final ReportsPlugin plugin;
    private final Map<UUID, String> playerCurrentPeriods = new HashMap<>();

    public ReportStatsCmd(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("You must be a player");
            return true;
        }

        Player player = (Player) sender;

        if (args.length != 1) {
            player.sendMessage(plugin.getCfgMgr().getWrongUsageMessage());
            return true;
        }

        String moderatorName = args[0];
        UUID moderatorUUID = getUUIDFromName(moderatorName);
        if (moderatorUUID == null) {
            player.sendMessage(plugin.getCfgMgr().getPlayerNotFoundMessage().replace("%reported_player%", moderatorName));
            return true;
        }

        openStatsGUI(player, moderatorName, "all_time");
        return true;
    }

    public void openStatsGUI(Player player, String modName, String period) {
        UUID modUUID = getUUIDFromName(modName);
        if (modUUID == null) return;
        playerCurrentPeriods.put(player.getUniqueId(), period);

        StatsResult res = getStatsForPeriod(modUUID, period);
        String periodFormat = getPeriodFormat(period);
        String title = plugin.getCfgMgr().getReportStatsGuiTitle()
            .replace("%moderator_name%", modName)
            .replace("%period%", periodFormat);
            
        Inventory inv = Bukkit.createInventory(null, 27, title);
        
        Material mat = plugin.getCfgMgr().getMaterial(plugin.getCfgMgr().getReportStatsInfoItemMaterial());
        if (mat == null) mat = Material.BOOK;

        ItemStack info = new ItemStack(mat);
        ItemMeta meta = info.getItemMeta();
        meta.setDisplayName(plugin.getCfgMgr().getReportStatsInfoItemName().replace("%moderator_name%", modName));
        
        List<String> lore = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        sdf.setTimeZone(TimeZone.getTimeZone("Europe/Moscow"));

        for (String line : plugin.getCfgMgr().getReportStatsInfoItemLore()) {
            line = line.replace("%moderator_name%", modName)
                       .replace("%closed_reports%", String.valueOf(res.closedReports))
                       .replace("%in_progress_reports%", String.valueOf(res.inProgressReports))
                       .replace("%total_reports%", String.valueOf(res.closedReports + res.inProgressReports))
                       .replace("%period%", periodFormat);
                       
            if (res.lastInteraction != null) {
                line = line.replace("%last_interaction%", sdf.format(res.lastInteraction));
            } else {
                line = line.replace("%last_interaction%", "нет данных");
            }
            lore.add(line);
        }
        meta.setLore(lore);
        info.setItemMeta(meta);

        int infoSlot = plugin.getCfgMgr().getReportStatsInfoItemSlot();
        if (infoSlot < 0 || infoSlot > 26) infoSlot = 13;
        inv.setItem(infoSlot, info);

        Material bgMat = plugin.getCfgMgr().getMaterial(plugin.getCfgMgr().getReportStatsBackgroundMaterial());
        if (bgMat == null) bgMat = Material.STONE;
        ItemStack filler = new ItemStack(bgMat);
        ItemMeta fMeta = filler.getItemMeta();
        fMeta.setDisplayName(plugin.getCfgMgr().getReportStatsBackgroundName());
        filler.setItemMeta(fMeta);

        int bgSlot = plugin.getCfgMgr().getReportStatsBackgroundSlot();
        if (bgSlot == -1) {
            for (int i = 0; i < 27; i++) {
                if (i != infoSlot) inv.setItem(i, filler);
            }
        } else if (bgSlot >= 0 && bgSlot <= 26) {
            inv.setItem(bgSlot, filler);
        }

        player.openInventory(inv);
    }

    public void openStatsGUIForPlayer(Player player, String modName) {
        String period = playerCurrentPeriods.getOrDefault(player.getUniqueId(), "all_time");
        openStatsGUI(player, modName, period);
    }

    public void updateStatsGUI(Player player, String modName, String period) {
        UUID modUUID = getUUIDFromName(modName);
        if (modUUID == null) return;
        playerCurrentPeriods.put(player.getUniqueId(), period);

        StatsResult res = getStatsForPeriod(modUUID, period);
        String periodFormat = getPeriodFormat(period);
        Inventory inv = player.getOpenInventory().getTopInventory();

        Material mat = plugin.getCfgMgr().getMaterial(plugin.getCfgMgr().getReportStatsInfoItemMaterial());
        if (mat == null) mat = Material.BOOK;
        ItemStack info = new ItemStack(mat);
        ItemMeta meta = info.getItemMeta();
        meta.setDisplayName(plugin.getCfgMgr().getReportStatsInfoItemName().replace("%moderator_name%", modName));

        List<String> lore = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        sdf.setTimeZone(TimeZone.getTimeZone("Europe/Moscow"));

        for (String line : plugin.getCfgMgr().getReportStatsInfoItemLore()) {
            line = line.replace("%moderator_name%", modName)
                       .replace("%closed_reports%", String.valueOf(res.closedReports))
                       .replace("%in_progress_reports%", String.valueOf(res.inProgressReports))
                       .replace("%total_reports%", String.valueOf(res.closedReports + res.inProgressReports))
                       .replace("%period%", periodFormat);
            if (res.lastInteraction != null) {
                line = line.replace("%last_interaction%", sdf.format(res.lastInteraction));
            } else {
                line = line.replace("%last_interaction%", "нет данных");
            }
            lore.add(line);
        }
        meta.setLore(lore);
        info.setItemMeta(meta);

        int infoSlot = plugin.getCfgMgr().getReportStatsInfoItemSlot();
        if (infoSlot < 0 || infoSlot > 26) infoSlot = 13;
        inv.setItem(infoSlot, info);
    }

    private static class StatsResult {
        public int closedReports;
        public int inProgressReports;
        public Date lastInteraction;

        public StatsResult(int c, int i, Date l) {
            this.closedReports = c;
            this.inProgressReports = i;
            this.lastInteraction = l;
        }
    }

    private StatsResult getStatsForPeriod(UUID modUUID, String period) {
        int closed = 0, inProgress = 0;
        Date last = null;
        long ms = 0;

        switch (period) {
            case "month": ms = plugin.getCfgMgr().getTimePeriodMonthDays() * 86400000L; break;
            case "week": ms = plugin.getCfgMgr().getTimePeriodWeekDays() * 86400000L; break;
            case "day": ms = plugin.getCfgMgr().getTimePeriodDayDays() * 86400000L; break;
            default: ms = Long.MAX_VALUE; break;
        }

        long threshold = ms == Long.MAX_VALUE ? 0 : System.currentTimeMillis() - ms;
        for (Report r : plugin.getReportMgr().getReports()) {
            if (r.getResolverId() != null && r.getResolverId().equals(modUUID)) {
                if (period.equals("all_time") || r.getDate().getTime() >= threshold) {
                    if (r.getStatus() == ReportStatus.CLOSED) closed++;
                    else if (r.getStatus() == ReportStatus.IN_PROGRESS) inProgress++;
                    if (last == null || r.getDate().after(last)) last = r.getDate();
                }
            }
        }
        return new StatsResult(closed, inProgress, last);
    }

    private String getPeriodFormat(String period) {
        CfgMgr cfg = plugin.getCfgMgr();
        switch (period) {
            case "month": return cfg.getTimePeriodMonthFormat();
            case "week": return cfg.getTimePeriodWeekFormat();
            case "day": return cfg.getTimePeriodDayFormat();
            default: return cfg.getTimePeriodAllTimeFormat();
        }
    }

    private UUID getUUIDFromName(String name) {
        Player p = Bukkit.getPlayer(name);
        return p != null ? p.getUniqueId() : null;
    }

    public void switchToNextPeriod(Player player, String modName) {
        String cur = playerCurrentPeriods.getOrDefault(player.getUniqueId(), "all_time");
        String next;
        switch (cur) {
            case "all_time": next = "day"; break;
            case "day": next = "week"; break;
            case "week": next = "month"; break;
            default: next = "all_time"; break;
        }
        playerCurrentPeriods.put(player.getUniqueId(), next);
        updateStatsGUI(player, modName, next);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) list.add(p.getName());
            }
        }
        return list;
    }
}
