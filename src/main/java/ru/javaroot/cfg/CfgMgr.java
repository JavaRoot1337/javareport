package ru.javaroot.cfg;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.db.ReportStatus;

public class CfgMgr {
    private final ReportsPlugin plugin;
    private FileConfiguration config;
    private FileConfiguration msg;
    private final File configFile;
    private final File msgFile;

    public CfgMgr(ReportsPlugin plugin) {
        this.plugin = plugin;
        this.configFile = new File(plugin.getDataFolder(), "config.yml");
        this.msgFile = new File(plugin.getDataFolder(), "message.yml");
        
        if (!configFile.exists()) plugin.saveResource("config.yml", false);
        if (!msgFile.exists()) plugin.saveResource("message.yml", false);

        this.config = YamlConfiguration.loadConfiguration(configFile);
        this.msg = YamlConfiguration.loadConfiguration(msgFile);
    }

    public void reloadConfig() {
        config = YamlConfiguration.loadConfiguration(configFile);
        msg = YamlConfiguration.loadConfiguration(msgFile);
    }

    public FileConfiguration getConfig() { return config; }
    public FileConfiguration getMsg() { return msg; }

    public void saveConfig() {
        try { config.save(configFile); } catch (IOException ignored) {}
    }

    public int getCooldownTime() { return config.getInt("reports.cooldown_time"); }
    public int getMaxReasonLength() { return config.getInt("reports.max_reason_length"); }
    public boolean isAllowSelfReporting() { return config.getBoolean("reports.allow_self_reporting"); }

    public String getMessage(String path) { return colorize(msg.getString(path)); }

    public String colorize(String message) {
        if (message == null) return "";
        if (hasHexColorSupport()) return ChatColor.translateAlternateColorCodes('&', message);
        return ChatColor.translateAlternateColorCodes('&', convertHexColors(message));
    }

    private boolean hasHexColorSupport() {
        try {
            ChatColor.class.getDeclaredMethod("of", java.awt.Color.class);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private String convertHexColors(String message) {
        if (message == null) return "";
        Pattern hexPattern = Pattern.compile("#([A-Fa-f0-9]{6})");
        Matcher matcher = hexPattern.matcher(message);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hexColor = matcher.group(1);
            StringBuilder replacement = new StringBuilder("&x");
            for (char c : hexColor.toCharArray()) replacement.append("&").append(c);
            matcher.appendReplacement(buffer, replacement.toString());
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    public String getReportUsageMessage() { return getMessage("messages.player.usage"); }
    public String getSelfReportErrorMessage() { return getMessage("messages.player.self_report_error"); }
    public String getPlayerNotFoundMessage() { return getMessage("messages.player.player_not_found"); }
    public String getCooldownErrorMessage() { return getMessage("messages.player.cooldown_error"); }
    public String getReportSentMessage() { return getMessage("messages.player.report_sent"); }
    public String getNewReportBroadcastMessage() { return getMessage("messages.admin.new_report_broadcast"); }
    public String getMarkedInProgressMessage() { return getMessage("messages.admin.marked_in_progress"); }
    public String getMarkedClosedMessage() { return getMessage("messages.admin.marked_closed"); }
    public String getReportDeletedMessage() { return getMessage("messages.admin.report_deleted"); }
    public String getReportNotFoundMessage() { return getMessage("messages.admin.report_not_found"); }
    public String getProcessingErrorMessage() { return getMessage("messages.admin.processing_error"); }
    public String getNoPermissionMessage() { return getMessage("messages.common.no_permission"); }
    public String getWrongUsageMessage() { return getMessage("messages.common.wrong_usage"); }

    public boolean areNotificationsEnabled() { return msg.getBoolean("messages.notifications.enabled"); }
    public String getNotificationInProgressMessage() { return getMessage("messages.notifications.reporter_messages.in_progress"); }
    public String getNotificationAcceptedMessage() { return getMessage("messages.notifications.reporter_messages.accepted"); }
    public String getNotificationClosedMessage() { return getMessage("messages.notifications.reporter_messages.closed"); }
    public String getNotificationDeletedMessage() { return getMessage("messages.notifications.reporter_messages.deleted"); }

    public String getMainMenuTitle() { return getMessage("gui.main_menu_title"); }
    public String getControlMenuTitle() { return getMessage("gui.control_menu_title"); }

    public String getStatusColor(ReportStatus status) {
        String colorPath = "gui.status_colors.";
        switch (status) {
            case NEW: return msg.getString(colorPath + "new");
            case IN_PROGRESS: return msg.getString(colorPath + "in_progress");
            case CLOSED: return msg.getString(colorPath + "closed");
            default: return "#FFFFFF";
        }
    }

    public String getBackButtonText() { return getMessage("gui.messages.gui_elements.back_button"); }
    public String getPreviousPageButtonText() { return getMessage("gui.messages.gui_elements.previous_page_button"); }
    public String getNextPageButtonText() { return getMessage("gui.messages.gui_elements.next_page_button"); }
    public String getRefreshButtonText() { return getMessage("gui.messages.gui_elements.refresh_button"); }
    public String getAllFilterText() { return getMessage("gui.messages.gui_elements.all_filter"); }
    public String getNewFilterText() { return getMessage("gui.messages.gui_elements.new_filter"); }
    public String getInProgressFilterText() { return getMessage("gui.messages.gui_elements.in_progress_filter"); }
    public String getClosedFilterText() { return getMessage("gui.messages.gui_elements.closed_filter"); }
    public String getMarkInProgressText() { return getMessage("gui.messages.gui_elements.mark_in_progress"); }
    public String getMarkClosedText() { return getMessage("gui.messages.gui_elements.mark_closed"); }
    public String getDeleteReportText() { return getMessage("gui.messages.gui_elements.delete_report"); }
    public String getBackToListText() { return getMessage("gui.messages.gui_elements.back_to_list"); }

    public String getReportItemName() { return getMessage("gui.report_display.item_name"); }

    public String getReportStatusFormat(ReportStatus status) {
        String statusPath = "gui.report_display.status_format.";
        switch (status) {
            case NEW: return getMessage(statusPath + "new");
            case IN_PROGRESS: return getMessage(statusPath + "in_progress");
            case CLOSED: return getMessage(statusPath + "closed");
            default: return "&7";
        }
    }

    public List<String> getReportLore() {
        List<String> lore = msg.getStringList("gui.report_display.lore");
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) coloredLore.add(colorize(line));
        return coloredLore;
    }

    public String getFolderMenuTitle() { return getMessage("gui.folder_menu_title"); }
    
    public String getFolderItemName() { return getMessage("gui.folder_display.item_name"); }
    
    public Material getFolderMaterial() { return getMaterial(msg.getString("gui.folder_display.material", "CHEST")); }
    
    public List<String> getFolderLore() {
        List<String> lore = msg.getStringList("gui.folder_display.lore");
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) coloredLore.add(colorize(line));
        return coloredLore;
    }
    
    public String getFilterDisplayName(ReportStatus filter) {
        if (filter == null) return ChatColor.stripColor(getAllFilterText());
        switch (filter) {
            case NEW: return ChatColor.stripColor(getNewFilterText());
            case IN_PROGRESS: return ChatColor.stripColor(getInProgressFilterText());
            case CLOSED: return ChatColor.stripColor(getClosedFilterText());
            default: return ChatColor.stripColor(getAllFilterText());
        }
    }

    public String getReportStatsGuiTitle() { return getMessage("report_stats_gui.title"); }
    public String getReportStatsInfoItemName() { return getMessage("report_stats_gui.info_item.name"); }

    public List<String> getReportStatsInfoItemLore() {
        List<String> lore = msg.getStringList("report_stats_gui.info_item.lore");
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) coloredLore.add(colorize(line));
        return coloredLore;
    }

    public String getReportStatsInfoItemMaterial() { return msg.getString("report_stats_gui.info_item.material"); }
    public int getReportStatsInfoItemSlot() { return msg.getInt("report_stats_gui.info_item.slot"); }
    public String getReportStatsBackgroundMaterial() { return msg.getString("report_stats_gui.background.material"); }
    public String getReportStatsBackgroundName() { return getMessage("report_stats_gui.background.name"); }
    public int getReportStatsBackgroundSlot() { return msg.getInt("report_stats_gui.background.slot"); }

    public String getTimePeriodAllTimeName() { return getMessage("report_stats_gui.time_periods.all_time.name"); }
    public String getTimePeriodAllTimeFormat() { return getMessage("report_stats_gui.time_periods.all_time.format"); }
    public String getTimePeriodMonthName() { return getMessage("report_stats_gui.time_periods.month.name"); }
    public String getTimePeriodMonthFormat() { return getMessage("report_stats_gui.time_periods.month.format"); }
    public int getTimePeriodMonthDays() { return msg.getInt("report_stats_gui.time_periods.month.days"); }
    public String getTimePeriodWeekName() { return getMessage("report_stats_gui.time_periods.week.name"); }
    public String getTimePeriodWeekFormat() { return getMessage("report_stats_gui.time_periods.week.format"); }
    public int getTimePeriodWeekDays() { return msg.getInt("report_stats_gui.time_periods.week.days"); }
    public String getTimePeriodDayName() { return getMessage("report_stats_gui.time_periods.day.name"); }
    public String getTimePeriodDayFormat() { return getMessage("report_stats_gui.time_periods.day.format"); }
    public int getTimePeriodDayDays() { return msg.getInt("report_stats_gui.time_periods.day.days"); }

    public Material getMaterial(String materialName) {
        Material material = Material.getMaterial(materialName);
        if (material != null) return material;
        
        switch (materialName) {
            case "REDSTONE": return Material.getMaterial("REDSTONE_DUST");
            case "GLOWSTONE_DUST": return Material.getMaterial("GLOWSTONE");
            case "GREEN_DYE":
            case "ORANGE_DYE":
                Material ink = Material.getMaterial("INK_SACK");
                return ink != null ? ink : Material.getMaterial("GREEN_INK_SAC");
            case "BLACK_STAINED_GLASS_PANE":
            case "GRAY_STAINED_GLASS_PANE":
                return Material.getMaterial("STAINED_GLASS_PANE");
        }
        return Material.STONE; 
    }
}
