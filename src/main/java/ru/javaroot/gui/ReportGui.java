package ru.javaroot.gui;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.cfg.CfgMgr;
import ru.javaroot.db.Report;
import ru.javaroot.db.ReportStatus;

public class ReportGui {
    private final ReportsPlugin plugin;
    private static final int REPORTS_PER_PAGE = 45;

    public ReportGui(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    private static class ReportGuiEntry {
        boolean isFolder;
        String reportedName;
        List<Report> reports;
        Report singleReport;

        ReportGuiEntry(Report singleReport) {
            this.isFolder = false;
            this.singleReport = singleReport;
        }

        ReportGuiEntry(String reportedName, List<Report> reports) {
            this.isFolder = true;
            this.reportedName = reportedName;
            this.reports = reports;
        }
    }

    public void openReportsMenu(Player player) {
        openReportsMenu(player, 1, ReportStatus.NEW);
    }

    public void openReportsMenu(Player player, int page, ReportStatus filter) {
        List<Report> allReports = filter == null ? plugin.getReportMgr().getReports() : plugin.getReportMgr().getReportsByStatus(filter);
        
        Map<String, List<Report>> grouped = new LinkedHashMap<>();
        for (Report r : allReports) {
            grouped.computeIfAbsent(r.getReportedName(), k -> new ArrayList<>()).add(r);
        }

        List<ReportGuiEntry> entries = new ArrayList<>();
        for (Map.Entry<String, List<Report>> entry : grouped.entrySet()) {
            if (entry.getValue().size() > 1) {
                entries.add(new ReportGuiEntry(entry.getKey(), entry.getValue()));
            } else {
                entries.add(new ReportGuiEntry(entry.getValue().get(0)));
            }
        }

        int totalPages = (int) Math.ceil((double) entries.size() / REPORTS_PER_PAGE);
        page = Math.max(1, Math.min(page, totalPages == 0 ? 1 : totalPages));

        String title = plugin.getCfgMgr().getMainMenuTitle()
                .replace("%page%", String.valueOf(page))
                .replace("%total_pages%", String.valueOf(totalPages == 0 ? 1 : totalPages))
                .replace("%filter%", plugin.getCfgMgr().getFilterDisplayName(filter));
        Inventory inventory = Bukkit.createInventory(null, 54, title);

        int startIndex = (page - 1) * REPORTS_PER_PAGE;
        int endIndex = Math.min(startIndex + REPORTS_PER_PAGE, entries.size());

        for (int i = startIndex; i < endIndex; i++) {
            ReportGuiEntry entry = entries.get(i);
            ItemStack item = entry.isFolder ? createFolderItem(entry) : createReportItem(entry.singleReport);
            int slot = i - startIndex;
            if (slot >= 45) break; 
            inventory.setItem(slot, item);
        }

        addNavigationItems(inventory, page, totalPages, filter);
        player.openInventory(inventory);
    }

    public void openFolderMenu(Player player, String reportedName, int page, ReportStatus filter) {
        List<Report> allReports = filter == null ? plugin.getReportMgr().getReports() : plugin.getReportMgr().getReportsByStatus(filter);
        List<Report> folderReports = new ArrayList<>();
        for (Report r : allReports) {
            if (r.getReportedName().equalsIgnoreCase(reportedName)) {
                folderReports.add(r);
            }
        }

        int totalPages = (int) Math.ceil((double) folderReports.size() / REPORTS_PER_PAGE);
        page = Math.max(1, Math.min(page, totalPages == 0 ? 1 : totalPages));

        String title = plugin.getCfgMgr().getFolderMenuTitle()
                .replace("%player%", reportedName)
                .replace("%page%", String.valueOf(page))
                .replace("%filter%", plugin.getCfgMgr().getFilterDisplayName(filter));
        Inventory inventory = Bukkit.createInventory(null, 54, title);

        int startIndex = (page - 1) * REPORTS_PER_PAGE;
        int endIndex = Math.min(startIndex + REPORTS_PER_PAGE, folderReports.size());

        for (int i = startIndex; i < endIndex; i++) {
            Report report = folderReports.get(i);
            ItemStack item = createReportItem(report);
            int slot = i - startIndex;
            if (slot >= 45) break; 
            inventory.setItem(slot, item);
        }

        addNavigationItems(inventory, page, totalPages, filter);
        player.openInventory(inventory);
    }

    private ItemStack createFolderItem(ReportGuiEntry entry) {
        ItemStack item = new ItemStack(plugin.getCfgMgr().getFolderMaterial());
        ItemMeta meta = item.getItemMeta();

        String itemName = plugin.getCfgMgr().getFolderItemName().replace("%player%", entry.reportedName);
        meta.setDisplayName(itemName);

        long newCount = entry.reports.stream().filter(r -> r.getStatus() == ReportStatus.NEW).count();
        long progCount = entry.reports.stream().filter(r -> r.getStatus() == ReportStatus.IN_PROGRESS).count();
        long closedCount = entry.reports.stream().filter(r -> r.getStatus() == ReportStatus.CLOSED).count();

        List<String> lore = new ArrayList<>();
        List<String> configLore = plugin.getCfgMgr().getFolderLore();
        for (String loreLine : configLore) {
            String formattedLine = loreLine
                    .replace("%count%", String.valueOf(entry.reports.size()))
                    .replace("%new_count%", String.valueOf(newCount))
                    .replace("%progress_count%", String.valueOf(progCount))
                    .replace("%closed_count%", String.valueOf(closedCount));
            lore.add(formattedLine);
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createReportItem(Report report) {
        ItemStack item = new ItemStack(plugin.getCfgMgr().getMaterial("PAPER"));
        ItemMeta meta = item.getItemMeta();

        String itemName = plugin.getCfgMgr().getReportItemName().replace("%id%", String.valueOf(report.getId()));
        meta.setDisplayName(itemName);

        List<String> lore = new ArrayList<>();
        List<String> configLore = plugin.getCfgMgr().getReportLore();
        for (String loreLine : configLore) {
            String statusText = plugin.getCfgMgr().getReportStatusFormat(report.getStatus());
            String statusColor = plugin.getCfgMgr().colorize(plugin.getCfgMgr().getStatusColor(report.getStatus()));
            String formattedLine = loreLine
                    .replace("%reporter%", report.getReporterName())
                    .replace("%reported%", report.getReportedName())
                    .replace("%reason%", report.getReason())
                    .replace("%date%", new SimpleDateFormat("dd.MM.yyyy HH:mm").format(report.getDate()))
                    .replace("%status%", statusColor + statusText)
                    .replace("%status_color%", "")
                    .replace("%resolver%", report.getResolverName() != null ? report.getResolverName() : "Неизвестно");
            lore.add(formattedLine);
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private void addNavigationItems(Inventory inventory, int currentPage, int totalPages, ReportStatus filter) {
        CfgMgr cfg = plugin.getCfgMgr();
        
        ItemStack backItem = new ItemStack(cfg.getMaterial("ARROW"));
        ItemMeta backMeta = backItem.getItemMeta();
        backMeta.setDisplayName(cfg.getBackButtonText());
        backItem.setItemMeta(backMeta);
        inventory.setItem(45, backItem);

        if (currentPage > 1) {
            ItemStack prevItem = new ItemStack(cfg.getMaterial("PAPER"));
            ItemMeta prevMeta = prevItem.getItemMeta();
            prevMeta.setDisplayName(cfg.getPreviousPageButtonText().replace("%page%", String.valueOf(currentPage - 1)));
            prevItem.setItemMeta(prevMeta);
            inventory.setItem(46, prevItem);
        }

        ItemStack newFilter = new ItemStack(cfg.getMaterial("REDSTONE"));
        ItemMeta newMeta = newFilter.getItemMeta();
        newMeta.setDisplayName((filter == ReportStatus.NEW ? ChatColor.GREEN : ChatColor.GRAY) + ChatColor.stripColor(cfg.getNewFilterText()));
        newFilter.setItemMeta(newMeta);
        inventory.setItem(47, newFilter);

        ItemStack progressFilter = new ItemStack(cfg.getMaterial("GLOWSTONE_DUST"));
        ItemMeta progressMeta = progressFilter.getItemMeta();
        progressMeta.setDisplayName((filter == ReportStatus.IN_PROGRESS ? ChatColor.GREEN : ChatColor.GRAY) + ChatColor.stripColor(cfg.getInProgressFilterText()));
        progressFilter.setItemMeta(progressMeta);
        inventory.setItem(48, progressFilter);

        ItemStack closedFilter = new ItemStack(cfg.getMaterial("GREEN_DYE"));
        ItemMeta closedMeta = closedFilter.getItemMeta();
        closedMeta.setDisplayName((filter == ReportStatus.CLOSED ? ChatColor.GREEN : ChatColor.GRAY) + ChatColor.stripColor(cfg.getClosedFilterText()));
        closedFilter.setItemMeta(closedMeta);
        inventory.setItem(49, closedFilter);

        ItemStack allFilter = new ItemStack(cfg.getMaterial("EMERALD"));
        ItemMeta allMeta = allFilter.getItemMeta();
        allMeta.setDisplayName((filter == null ? ChatColor.GREEN : ChatColor.GRAY) + ChatColor.stripColor(cfg.getAllFilterText()));
        allFilter.setItemMeta(allMeta);
        inventory.setItem(50, allFilter);

        if (currentPage < totalPages) {
            ItemStack nextItem = new ItemStack(cfg.getMaterial("PAPER"));
            ItemMeta nextMeta = nextItem.getItemMeta();
            nextMeta.setDisplayName(cfg.getNextPageButtonText().replace("%page%", String.valueOf(currentPage + 1)));
            nextItem.setItemMeta(nextMeta);
            inventory.setItem(51, nextItem);
        }

        ItemStack refreshItem = new ItemStack(cfg.getMaterial("COMPASS"));
        ItemMeta refreshMeta = refreshItem.getItemMeta();
        refreshMeta.setDisplayName(cfg.getRefreshButtonText());
        refreshItem.setItemMeta(refreshMeta);
        inventory.setItem(52, refreshItem);
    }

    public void handleInventoryClick(InventoryClickEvent event, boolean isFolderMenu) {
        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) return;

        String inventoryTitle = event.getView().getTitle();
        String[] titleParts = inventoryTitle.split(" - ");
        int currentPage = 1;
        ReportStatus filter = null;
        String folderPlayer = null;

        if (isFolderMenu) {
            String prefix = ChatColor.stripColor(plugin.getCfgMgr().getFolderMenuTitle().split("%")[0]);
            folderPlayer = ChatColor.stripColor(titleParts[0]).replace(prefix, "").trim();
        }

        if (titleParts.length >= 2) {
            try {
                String[] pageParts = titleParts[1].split(" ");
                if (pageParts.length >= 2) {
                    currentPage = Integer.parseInt(pageParts[1].replace(",", ""));
                }
            } catch (NumberFormatException ignored) {}

            if (titleParts.length >= 3) {
                String filterPart = titleParts[2];
                if (filterPart.contains(ChatColor.stripColor(plugin.getCfgMgr().getNewFilterText()))) filter = ReportStatus.NEW;
                else if (filterPart.contains(ChatColor.stripColor(plugin.getCfgMgr().getInProgressFilterText()))) filter = ReportStatus.IN_PROGRESS;
                else if (filterPart.contains(ChatColor.stripColor(plugin.getCfgMgr().getClosedFilterText()))) filter = ReportStatus.CLOSED;
                else filter = null;
            }
        }

        if (clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName()) {
            String displayName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());
            CfgMgr cfg = plugin.getCfgMgr();

            if (displayName.equals(ChatColor.stripColor(cfg.getBackButtonText()))) {
                if (isFolderMenu) {
                    openReportsMenu(player, 1, filter);
                } else {
                    player.closeInventory();
                }
                return;
            }
            if (displayName.startsWith(ChatColor.stripColor(cfg.getPreviousPageButtonText().replace("%page%", "")))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, currentPage - 1, filter);
                else openReportsMenu(player, currentPage - 1, filter);
                return;
            }
            if (displayName.startsWith(ChatColor.stripColor(cfg.getNextPageButtonText().replace("%page%", "")))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, currentPage + 1, filter);
                else openReportsMenu(player, currentPage + 1, filter);
                return;
            }
            if (displayName.equals(ChatColor.stripColor(cfg.getNewFilterText()))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, 1, ReportStatus.NEW);
                else openReportsMenu(player, 1, ReportStatus.NEW);
                return;
            }
            if (displayName.equals(ChatColor.stripColor(cfg.getInProgressFilterText()))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, 1, ReportStatus.IN_PROGRESS);
                else openReportsMenu(player, 1, ReportStatus.IN_PROGRESS);
                return;
            }
            if (displayName.equals(ChatColor.stripColor(cfg.getClosedFilterText()))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, 1, ReportStatus.CLOSED);
                else openReportsMenu(player, 1, ReportStatus.CLOSED);
                return;
            }
            if (displayName.equals(ChatColor.stripColor(cfg.getAllFilterText()))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, 1, null);
                else openReportsMenu(player, 1, null);
                return;
            }
            if (displayName.equals(ChatColor.stripColor(cfg.getRefreshButtonText()))) {
                if (isFolderMenu) openFolderMenu(player, folderPlayer, currentPage, filter);
                else openReportsMenu(player, currentPage, filter);
                return;
            }
            
            String folderPrefix = ChatColor.stripColor(cfg.getFolderItemName().replace("%player%", "")).trim();
            if (!isFolderMenu && displayName.startsWith(folderPrefix)) {
                String reportedName = displayName.substring(folderPrefix.length()).trim();
                openFolderMenu(player, reportedName, 1, filter);
                return;
            }

            if (displayName.startsWith("Репорт #")) {
                int reportId = Integer.parseInt(displayName.substring(8)); 
                openReportControlMenu(player, reportId, isFolderMenu, folderPlayer, currentPage, filter);
            }
        }
    }

    private void openReportControlMenu(Player player, int reportId, boolean fromFolder, String folderPlayer, int fromPage, ReportStatus fromFilter) {
        Report report = plugin.getReportMgr().getReportById(reportId);
        CfgMgr cfg = plugin.getCfgMgr();
        if (report == null) {
            player.sendMessage(cfg.getReportNotFoundMessage().replace("%report_id%", String.valueOf(reportId)));
            return;
        }

        String title = cfg.getControlMenuTitle().replace("%report_id%", String.valueOf(reportId));
        if (fromFolder) {
            title += " [F:" + folderPlayer + ":" + fromPage + ":" + (fromFilter == null ? "ALL" : fromFilter.name()) + "]";
        }
        Inventory inventory = Bukkit.createInventory(null, 27, title);

        inventory.setItem(4, createReportItem(report));

        ItemStack markInProgress = new ItemStack(cfg.getMaterial("GLOWSTONE_DUST"));
        ItemMeta inProgressMeta = markInProgress.getItemMeta();
        inProgressMeta.setDisplayName(cfg.getMarkInProgressText());
        markInProgress.setItemMeta(inProgressMeta);
        inventory.setItem(11, markInProgress);

        ItemStack markClosed = new ItemStack(cfg.getMaterial("GREEN_DYE"));
        ItemMeta closedMeta = markClosed.getItemMeta();
        closedMeta.setDisplayName(cfg.getMarkClosedText());
        markClosed.setItemMeta(closedMeta);
        inventory.setItem(13, markClosed);

        ItemStack deleteReport = new ItemStack(cfg.getMaterial("REDSTONE"));
        ItemMeta deleteMeta = deleteReport.getItemMeta();
        deleteMeta.setDisplayName(cfg.getDeleteReportText());
        deleteReport.setItemMeta(deleteMeta);
        inventory.setItem(15, deleteReport);

        ItemStack backItem = new ItemStack(cfg.getMaterial("ARROW"));
        ItemMeta backMeta = backItem.getItemMeta();
        backMeta.setDisplayName(cfg.getBackToListText());
        backItem.setItemMeta(backMeta);
        inventory.setItem(22, backItem);

        player.openInventory(inventory);
    }

    public void handleReportControlClick(InventoryClickEvent event) {
        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) return;

        int reportId = 0;
        boolean fromFolder = false;
        String folderPlayer = null;
        int fromPage = 1;
        ReportStatus fromFilter = null;
        
        try {
            String titleStr = event.getView().getTitle();
            String idPart = titleStr.replace("Управление репортом #", "");
            if (idPart.contains(" [F:")) {
                String[] parts = idPart.split(" \\[F:");
                reportId = Integer.parseInt(parts[0].trim());
                
                String[] metaParts = parts[1].replace("]", "").split(":");
                folderPlayer = metaParts[0];
                fromPage = Integer.parseInt(metaParts[1]);
                if (!metaParts[2].equals("ALL")) {
                    fromFilter = ReportStatus.valueOf(metaParts[2]);
                }
                fromFolder = true;
            } else {
                reportId = Integer.parseInt(idPart.trim());
            }
        } catch (Exception e) {
            player.sendMessage(plugin.getCfgMgr().getProcessingErrorMessage());
            return;
        }

        if (clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName()) {
            String displayName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());
            CfgMgr cfg = plugin.getCfgMgr();

            if (displayName.equals(ChatColor.stripColor(cfg.getMarkInProgressText()))) {
                plugin.getReportMgr().updateReportStatus(reportId, ReportStatus.IN_PROGRESS, player.getUniqueId(), player.getName());
                player.sendMessage(cfg.getMarkedInProgressMessage().replace("%report_id%", String.valueOf(reportId)));
                if (fromFolder) openFolderMenu(player, folderPlayer, fromPage, fromFilter);
                else openReportsMenu(player);
            } else if (displayName.equals(ChatColor.stripColor(cfg.getMarkClosedText()))) {
                plugin.getReportMgr().updateReportStatus(reportId, ReportStatus.CLOSED, player.getUniqueId(), player.getName());
                player.sendMessage(cfg.getMarkedClosedMessage().replace("%report_id%", String.valueOf(reportId)));
                if (fromFolder) openFolderMenu(player, folderPlayer, fromPage, fromFilter);
                else openReportsMenu(player);
            } else if (displayName.equals(ChatColor.stripColor(cfg.getDeleteReportText()))) {
                plugin.getReportMgr().deleteReport(reportId);
                player.sendMessage(cfg.getReportDeletedMessage().replace("%report_id%", String.valueOf(reportId)));
                if (fromFolder) openFolderMenu(player, folderPlayer, fromPage, fromFilter);
                else openReportsMenu(player);
            } else if (displayName.equals(ChatColor.stripColor(cfg.getBackToListText()))) {
                if (fromFolder) openFolderMenu(player, folderPlayer, fromPage, fromFilter);
                else openReportsMenu(player);
            }
        }
    }
}
