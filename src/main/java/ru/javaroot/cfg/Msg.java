package ru.javaroot.cfg;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import ru.javaroot.cfg.mig.CfgMig;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.plat.txt.Hex;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Msg {

    private final Hex hex;

    private final String reportSent;
    private final String reportUsage;
    private final String selfReport;
    private final String playerNotFound;
    private final String cooldown;
    private final String reasonEmpty;
    private final String reasonTooLong;

    private final List<String> broadcast;
    private final String consoleReport;
    private final String markedProgress;
    private final String markedClosed;
    private final String reportDeleted;
    private final String reportNotFound;
    private final String processingError;
    private final String reloaded;

    private final boolean notifEnabled;
    private final String notifProgress;
    private final String notifClosed;
    private final String notifDeleted;

    private final String noPerm;
    private final String playerOnly;
    private final String wrongUsage;
    private final String statsUsage;
    private final String sysUsage;
    private final String unknownValue;

    private final String mainMenuTitle;
    private final String folderMenuTitle;
    private final String controlMenuTitle;
    private final String statusColNew;
    private final String statusColProgress;
    private final String statusColClosed;

    private final String btnBack;
    private final String btnPrev;
    private final String btnNext;
    private final String btnRefresh;
    private final String filterAll;
    private final String filterNew;
    private final String filterProgress;
    private final String filterClosed;
    private final String actProgress;
    private final String actClosed;
    private final String actDelete;
    private final String actBackToList;
    private final String actTpReporter;
    private final String actTpReported;
    private final String actTpLocation;
    private final String tpOffline;
    private final String tpNoLoc;
    private final String tpDone;

    private final String reportItemName;
    private final List<String> reportLore;
    private final String statusNew;
    private final String statusProgress;
    private final String statusClosed;

    private final Material folderMat;
    private final String folderItemName;
    private final List<String> folderLore;

    private final String statsTitle;
    private final Material statsMat;
    private final int statsSlot;
    private final String statsItemName;
    private final List<String> statsLore;
    private final Material statsBgMat;
    private final String statsBgName;
    private final int statsBgSlot;
    private final String periodAllName;
    private final String periodAllFmt;
    private final String periodMonthName;
    private final String periodMonthFmt;
    private final int periodMonthDays;
    private final String periodWeekName;
    private final String periodWeekFmt;
    private final int periodWeekDays;
    private final String periodDayName;
    private final String periodDayFmt;
    private final int periodDayDays;

    private Msg(YamlConfiguration cfg) {
        this.hex = new Hex(readMap(cfg.getConfigurationSection("palette")));

        this.reportSent = cfg.getString("messages.player.report_sent", "%success%ʀᴇᴘ %muted%│ %text%ᴘᴇпᴏᴘᴛ ʜᴀ %accent%%reported_player% %text%ᴏᴛпᴘᴀʙлᴇʜ");
        this.reportUsage = cfg.getString("messages.player.usage", "%primary%ʀᴇᴘ %muted%│ %text%иᴄпᴏльзᴏʙᴀʜиᴇ: %primary%/report %accent%<игᴘᴏᴋ> <пᴘичиʜᴀ>");
        this.selfReport = cfg.getString("messages.player.self_report_error", "%danger%ʀᴇᴘ %muted%│ %text%ʜᴇльзя ᴏᴛпᴘᴀʙиᴛь ᴘᴇпᴏᴘᴛ ʜᴀ ᴄᴇбя");
        this.playerNotFound = cfg.getString("messages.player.player_not_found", "%danger%ʀᴇᴘ %muted%│ %text%игᴘᴏᴋ %accent%%reported_player% %text%ʜᴇ ʜᴀйдᴇʜ");
        this.cooldown = cfg.getString("messages.player.cooldown_error", "%warning%ʀᴇᴘ %muted%│ %text%ждитᴇ %warning%%time_left% %text%ᴄᴇᴋ");
        this.reasonEmpty = cfg.getString("messages.player.reason_empty", "%danger%ʀᴇᴘ %muted%│ %text%ʏᴋᴀжиᴛᴇ пᴘичиʜʏ ᴘᴇпᴏᴘᴛᴀ");
        this.reasonTooLong = cfg.getString("messages.player.reason_too_long", "%danger%ʀᴇᴘ %muted%│ %text%пᴘичиʜᴀ длиʜʜᴇᴇ %accent%%max% %text%ᴄиᴍʙᴏлᴏʙ");

        this.broadcast = List.copyOf(cfg.getStringList("messages.admin.new_report_broadcast"));
        this.consoleReport = cfg.getString("messages.admin.console_report", "[REP] %reporter% -> %reported_player%: %reason%");
        this.markedProgress = cfg.getString("messages.admin.marked_in_progress", "%warning%ʀᴇᴘ %muted%│ %text%ᴘᴇпᴏᴘᴛ %accent%#%report_id% %warning%ʙ ᴘᴀбᴏᴛᴇ");
        this.markedClosed = cfg.getString("messages.admin.marked_closed", "%success%ʀᴇᴘ %muted%│ %text%ᴘᴇпᴏᴘᴛ %accent%#%report_id% %success%зᴀᴋᴘыᴛ");
        this.reportDeleted = cfg.getString("messages.admin.report_deleted", "%danger%ʀᴇᴘ %muted%│ %text%ᴘᴇпᴏᴘᴛ %accent%#%report_id% %danger%ʏдᴀлᴇʜ");
        this.reportNotFound = cfg.getString("messages.admin.report_not_found", "%danger%ʀᴇᴘ %muted%│ %text%ᴘᴇпᴏᴘᴛ %accent%#%report_id% %text%ʜᴇ ʜᴀйдᴇʜ");
        this.processingError = cfg.getString("messages.admin.processing_error", "%danger%ʀᴇᴘ %muted%│ %text%ᴏшибᴋᴀ ᴏбᴘᴀбᴏᴛᴋи ᴘᴇпᴏᴘᴛᴀ");
        this.reloaded = cfg.getString("messages.admin.reloaded", "%success%ʀᴇᴘ %muted%│ %text%ᴋᴏʜфиг пᴇᴘᴇзᴀгᴘʏжᴇʜ (%accent%%ms% мᴄ%text%)");

        this.notifEnabled = cfg.getBoolean("messages.notifications.enabled", true);
        this.notifProgress = cfg.getString("messages.notifications.reporter_messages.in_progress", "");
        this.notifClosed = cfg.getString("messages.notifications.reporter_messages.closed", "");
        this.notifDeleted = cfg.getString("messages.notifications.reporter_messages.deleted", "");

        this.noPerm = cfg.getString("messages.common.no_permission", "%danger%ʀᴇᴘ %muted%│ %text%ʜᴇᴛ пᴘᴀʙ");
        this.playerOnly = cfg.getString("messages.common.player_only", "%danger%ʀᴇᴘ %muted%│ %text%ᴋᴏᴍᴀʜдᴀ ᴛᴏльᴋᴏ для игᴘᴏᴋᴀ");
        this.wrongUsage = cfg.getString("messages.common.wrong_usage", "%danger%ʀᴇᴘ %muted%│ %text%ʜᴇʙᴇᴘʜᴏᴇ иᴄпᴏльзᴏʙᴀʜиᴇ ᴋᴏᴍᴀʜды");
        this.statsUsage = cfg.getString("messages.common.stats_usage", "%primary%ʀᴇᴘ %muted%│ %text%иᴄпᴏльзᴏʙᴀʜиᴇ: %primary%/reportstats %accent%<ᴍᴏдᴇᴘᴀᴛᴏᴘ>");
        this.sysUsage = cfg.getString("messages.common.system_usage", "%primary%ʀᴇᴘ %muted%│ %text%иᴄпᴏльзᴏʙᴀʜиᴇ: %primary%/reportsystem %accent%<игᴘᴏᴋ> <пᴘичиʜᴀ>");
        this.unknownValue = cfg.getString("messages.common.unknown", "ʜᴇᴛ дᴀʜʜыx");

        this.mainMenuTitle = cfg.getString("gui.main_menu_title", "%primary%ᴘᴇпᴏᴘᴛы %muted%· %accent%%page%/%total_pages% %muted%· %filter%");
        this.folderMenuTitle = cfg.getString("gui.folder_menu_title", "%primary%пᴀпᴋᴀ: %accent%%player% %muted%· %page% · %filter%");
        this.controlMenuTitle = cfg.getString("gui.control_menu_title", "%primary%ᴘᴇпᴏᴘᴛ %accent%#%report_id%");
        this.statusColNew = cfg.getString("gui.status_colors.new", "%danger%");
        this.statusColProgress = cfg.getString("gui.status_colors.in_progress", "%warning%");
        this.statusColClosed = cfg.getString("gui.status_colors.closed", "%success%");

        this.btnBack = cfg.getString("gui.messages.gui_elements.back_button", "%warning%ʜᴀзᴀд");
        this.btnPrev = cfg.getString("gui.messages.gui_elements.previous_page_button", "%primary%‹ пᴘᴇд. (%page%)");
        this.btnNext = cfg.getString("gui.messages.gui_elements.next_page_button", "%primary%ᴄлᴇд. (%page%) ›");
        this.btnRefresh = cfg.getString("gui.messages.gui_elements.refresh_button", "%accent%ᴏбʜᴏʙиᴛь");
        this.filterAll = cfg.getString("gui.messages.gui_elements.all_filter", "ʙᴄᴇ");
        this.filterNew = cfg.getString("gui.messages.gui_elements.new_filter", "ʜᴏʙыᴇ");
        this.filterProgress = cfg.getString("gui.messages.gui_elements.in_progress_filter", "ʙ ᴘᴀбᴏᴛᴇ");
        this.filterClosed = cfg.getString("gui.messages.gui_elements.closed_filter", "зᴀᴋᴘыᴛыᴇ");
        this.actProgress = cfg.getString("gui.messages.gui_elements.mark_in_progress", "%warning%ʙзяᴛь ʙ ᴘᴀбᴏᴛʏ");
        this.actClosed = cfg.getString("gui.messages.gui_elements.mark_closed", "%success%зᴀᴋᴘыᴛь ᴘᴇпᴏᴘᴛ");
        this.actDelete = cfg.getString("gui.messages.gui_elements.delete_report", "%danger%ʏдᴀлиᴛь ᴘᴇпᴏᴘᴛ");
        this.actBackToList = cfg.getString("gui.messages.gui_elements.back_to_list", "%muted%ᴋ ᴄпиᴄᴋʏ");
        this.actTpReporter = cfg.getString("gui.messages.gui_elements.teleport_to_reporter", "%primary%ᴛп ᴋ ᴏᴛпᴘᴀʙиᴛᴇлю");
        this.actTpReported = cfg.getString("gui.messages.gui_elements.teleport_to_reported", "%accent%ᴛп ᴋ ʜᴀᴘʏшиᴛᴇлю");
        this.actTpLocation = cfg.getString("gui.messages.gui_elements.teleport_to_location", "%muted%ᴛп ʜᴀ ᴍᴇᴄᴛᴏ ᴘᴇпᴏᴘᴛᴀ");
        this.tpOffline = cfg.getString("gui.messages.actions.teleport_offline", "%danger%ʀᴇᴘ %muted%│ %text%игᴘᴏᴋ %accent%%player% %text%ʜᴇ ʙ ᴄᴇᴛи");
        this.tpNoLoc = cfg.getString("gui.messages.actions.teleport_no_location", "%warning%ʀᴇᴘ %muted%│ %text%ᴋᴏᴏᴘдиʜᴀᴛы ᴘᴇпᴏᴘᴛᴀ ʜᴇ ᴄᴏxᴘᴀʜᴇʜы");
        this.tpDone = cfg.getString("gui.messages.actions.teleport_done", "%success%ʀᴇᴘ %muted%│ %text%ᴛᴇлᴇпᴏᴘᴛᴀция ʙыпᴏлʜᴇʜᴀ");

        this.reportItemName = cfg.getString("gui.report_display.item_name", "%primary%ᴘᴇпᴏᴘᴛ %accent%#%id%");
        this.reportLore = List.copyOf(cfg.getStringList("gui.report_display.lore"));
        this.statusNew = cfg.getString("gui.report_display.status_format.new", "%danger%ʜᴏʙый");
        this.statusProgress = cfg.getString("gui.report_display.status_format.in_progress", "%warning%ʙ ᴘᴀбᴏᴛᴇ");
        this.statusClosed = cfg.getString("gui.report_display.status_format.closed", "%success%зᴀᴋᴘыᴛ");

        this.folderMat = parseMat(cfg.getString("gui.folder_display.material", "CHEST"), Material.CHEST);
        this.folderItemName = cfg.getString("gui.folder_display.item_name", "%primary%пᴀпᴋᴀ %muted%· %accent%%player%");
        this.folderLore = List.copyOf(cfg.getStringList("gui.folder_display.lore"));

        this.statsTitle = cfg.getString("report_stats_gui.title", "%primary%ᴄᴛᴀᴛиᴄᴛиᴋᴀ %muted%· %accent%%moderator_name%");
        this.statsMat = parseMat(cfg.getString("report_stats_gui.info_item.material", "BOOK"), Material.BOOK);
        this.statsSlot = clampSlot(cfg.getInt("report_stats_gui.info_item.slot", 13), 13);
        this.statsItemName = cfg.getString("report_stats_gui.info_item.name", "%primary%ᴍᴏдᴇᴘᴀᴛᴏᴘ %muted%· %accent%%moderator_name%");
        this.statsLore = List.copyOf(cfg.getStringList("report_stats_gui.info_item.lore"));
        this.statsBgMat = parseMat(cfg.getString("report_stats_gui.background.material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
        this.statsBgName = cfg.getString("report_stats_gui.background.name", " ");
        this.statsBgSlot = cfg.getInt("report_stats_gui.background.slot", -1);

        this.periodAllName = cfg.getString("report_stats_gui.time_periods.all_time.name", "зᴀ ʙᴄё ʙᴘᴇᴍя");
        this.periodAllFmt = cfg.getString("report_stats_gui.time_periods.all_time.format", "ʙᴄё ʙᴘᴇᴍя");
        this.periodMonthName = cfg.getString("report_stats_gui.time_periods.month.name", "зᴀ ᴍᴇᴄяц");
        this.periodMonthFmt = cfg.getString("report_stats_gui.time_periods.month.format", "ᴍᴇᴄяц");
        this.periodMonthDays = Math.max(1, cfg.getInt("report_stats_gui.time_periods.month.days", 30));
        this.periodWeekName = cfg.getString("report_stats_gui.time_periods.week.name", "зᴀ ʜᴇдᴇлю");
        this.periodWeekFmt = cfg.getString("report_stats_gui.time_periods.week.format", "ʜᴇдᴇля");
        this.periodWeekDays = Math.max(1, cfg.getInt("report_stats_gui.time_periods.week.days", 7));
        this.periodDayName = cfg.getString("report_stats_gui.time_periods.day.name", "зᴀ дᴇʜь");
        this.periodDayFmt = cfg.getString("report_stats_gui.time_periods.day.format", "дᴇʜь");
        this.periodDayDays = Math.max(1, cfg.getInt("report_stats_gui.time_periods.day.days", 1));
    }

    public static Msg load(Plugin plug) {
        CfgMig.ensureUpdated(plug, "message.yml", Set.of("palette"));
        return new Msg(YamlConfiguration.loadConfiguration(new File(plug.getDataFolder(), "message.yml")));
    }

    public static Msg fromYaml(YamlConfiguration yaml) {
        return new Msg(yaml);
    }

    public Component parse(String tpl, Map<String, String> vars) {
        return hex.parse(tpl, vars);
    }

    public Component parse(String tpl, Map<String, String> vars, Map<String, String> literalVars) {
        return hex.parse(tpl, vars, literalVars);
    }

    public Component itemName(String tpl, Map<String, String> vars) {
        return hex.parseItem(tpl, vars);
    }

    public List<Component> itemLore(List<String> lines, Map<String, String> vars, Map<String, String> literalVars) {
        return hex.parseLore(lines, vars, literalVars);
    }

    public void send(CommandSender snd, String tpl) {
        send(snd, tpl, Map.of(), Map.of());
    }

    public void send(CommandSender snd, String tpl, Map<String, String> vars) {
        send(snd, tpl, vars, Map.of());
    }

    public void send(CommandSender snd, String tpl, Map<String, String> vars, Map<String, String> literalVars) {
        Component comp = hex.parse(tpl, vars, literalVars);
        if (snd instanceof Player) {
            snd.sendMessage(comp);
            return;
        }
        String plain = PlainTextComponentSerializer.plainText().serialize(comp);
        snd.sendMessage(Component.text(normalizeConsole(plain)));
    }

    public static String normalizeConsole(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String prepared = raw.replace("\u0280\u1D07\u1D18", "rep");
        StringBuilder sb = new StringBuilder(prepared.length());
        for (int i = 0; i < prepared.length(); i++) {
            char c = prepared.charAt(i);
            sb.append(switch (c) {
                case '\u1D00' -> 'а';
                case '\u0299' -> 'в';
                case '\u1D07' -> 'е';
                case '\u1D0B' -> 'к';
                case '\u1D0D' -> 'м';
                case '\u029C' -> 'н';
                case '\u1D0F' -> 'о';
                case '\u1D18' -> 'р';
                case '\u0280' -> 'r';
                case '\u1D04' -> 'с';
                case '\u1D1B' -> 'т';
                case '\u028F' -> 'у';
                default -> c;
            });
        }
        return sb.toString();
    }

    public String plain(String tpl, Map<String, String> vars) {
        return Hex.applyVars(tpl, vars);
    }

    public String statusColor(ReportStatus status) {
        return switch (status) {
            case NEW -> statusColNew;
            case IN_PROGRESS -> statusColProgress;
            case CLOSED -> statusColClosed;
        };
    }

    public String statusLabel(ReportStatus status) {
        return switch (status) {
            case NEW -> statusNew;
            case IN_PROGRESS -> statusProgress;
            case CLOSED -> statusClosed;
        };
    }

    public String filterName(ReportStatus filter) {
        if (filter == null) {
            return hex.strip(filterAll);
        }
        return switch (filter) {
            case NEW -> hex.strip(filterNew);
            case IN_PROGRESS -> hex.strip(filterProgress);
            case CLOSED -> hex.strip(filterClosed);
        };
    }

    public String filterTitle(ReportStatus filter, boolean active) {
        String raw = filter == null ? filterAll : switch (filter) {
            case NEW -> filterNew;
            case IN_PROGRESS -> filterProgress;
            case CLOSED -> filterClosed;
        };
        String clean = hex.strip(raw);
        return (active ? "%success%▸ " : "%muted%") + clean;
    }

    public String periodFormat(String period) {
        return switch (period) {
            case "day" -> periodDayFmt;
            case "week" -> periodWeekFmt;
            case "month" -> periodMonthFmt;
            default -> periodAllFmt;
        };
    }

    public int periodDays(String period) {
        return switch (period) {
            case "day" -> periodDayDays;
            case "week" -> periodWeekDays;
            case "month" -> periodMonthDays;
            default -> 0;
        };
    }

    public static Material parseMat(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material mat = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        return mat != null ? mat : fallback;
    }

    private static int clampSlot(int slot, int def) {
        return (slot >= 0 && slot < 27) ? slot : def;
    }

    private static Map<String, String> readMap(ConfigurationSection sec) {
        if (sec == null) {
            return Map.of();
        }
        Map<String, String> out = new HashMap<>();
        for (String key : sec.getKeys(false)) {
            String val = sec.getString(key);
            if (val != null) {
                out.put(key, val);
            }
        }
        return out;
    }

    public String reportSent() { return reportSent; }
    public String reportUsage() { return reportUsage; }
    public String selfReport() { return selfReport; }
    public String playerNotFound() { return playerNotFound; }
    public String cooldown() { return cooldown; }
    public String reasonEmpty() { return reasonEmpty; }
    public String reasonTooLong() { return reasonTooLong; }
    public List<String> broadcast() { return broadcast; }
    public String consoleReport() { return consoleReport; }
    public String markedProgress() { return markedProgress; }
    public String markedClosed() { return markedClosed; }
    public String reportDeleted() { return reportDeleted; }
    public String reportNotFound() { return reportNotFound; }
    public String processingError() { return processingError; }
    public String reloaded() { return reloaded; }
    public boolean notifEnabled() { return notifEnabled; }
    public String notifProgress() { return notifProgress; }
    public String notifClosed() { return notifClosed; }
    public String notifDeleted() { return notifDeleted; }
    public String noPerm() { return noPerm; }
    public String playerOnly() { return playerOnly; }
    public String wrongUsage() { return wrongUsage; }
    public String statsUsage() { return statsUsage; }
    public String sysUsage() { return sysUsage; }
    public String unknownValue() { return unknownValue; }
    public String mainMenuTitle() { return mainMenuTitle; }
    public String folderMenuTitle() { return folderMenuTitle; }
    public String controlMenuTitle() { return controlMenuTitle; }
    public String btnBack() { return btnBack; }
    public String btnPrev() { return btnPrev; }
    public String btnNext() { return btnNext; }
    public String btnRefresh() { return btnRefresh; }
    public String actProgress() { return actProgress; }
    public String actClosed() { return actClosed; }
    public String actDelete() { return actDelete; }
    public String actBackToList() { return actBackToList; }
    public String actTpReporter() { return actTpReporter; }
    public String actTpReported() { return actTpReported; }
    public String actTpLocation() { return actTpLocation; }
    public String tpOffline() { return tpOffline; }
    public String tpNoLoc() { return tpNoLoc; }
    public String tpDone() { return tpDone; }
    public String reportItemName() { return reportItemName; }
    public List<String> reportLore() { return reportLore; }
    public Material folderMat() { return folderMat; }
    public String folderItemName() { return folderItemName; }
    public List<String> folderLore() { return folderLore; }
    public String statsTitle() { return statsTitle; }
    public Material statsMat() { return statsMat; }
    public int statsSlot() { return statsSlot; }
    public String statsItemName() { return statsItemName; }
    public List<String> statsLore() { return statsLore; }
    public Material statsBgMat() { return statsBgMat; }
    public String statsBgName() { return statsBgName; }
    public int statsBgSlot() { return statsBgSlot; }
    public String periodAllName() { return periodAllName; }
    public String periodMonthName() { return periodMonthName; }
    public String periodWeekName() { return periodWeekName; }
    public String periodDayName() { return periodDayName; }
}
