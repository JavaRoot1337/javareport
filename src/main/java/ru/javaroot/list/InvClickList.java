package ru.javaroot.list;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import ru.javaroot.ReportsPlugin;

public class InvClickList implements Listener {
    private final ReportsPlugin plugin;

    public InvClickList(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        
        String mainMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getMainMenuTitle().split("%")[0]);
        String controlMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getControlMenuTitle().split("%")[0]);
        String statsMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getReportStatsGuiTitle().split("%")[0]);
        String folderMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getFolderMenuTitle().split("%")[0]);
        String currentTitleStripped = ChatColor.stripColor(title);
        
        if (currentTitleStripped.startsWith(mainMenuStart)) {
            event.setCancelled(true);
            plugin.getReportGui().handleInventoryClick(event, false);
        } else if (currentTitleStripped.startsWith(folderMenuStart)) {
            event.setCancelled(true);
            plugin.getReportGui().handleInventoryClick(event, true);
        } else if (currentTitleStripped.startsWith(controlMenuStart)) {
            event.setCancelled(true);
            plugin.getReportGui().handleReportControlClick(event);
        } else if (currentTitleStripped.startsWith(statsMenuStart)) {
            event.setCancelled(true);
            if (event.getSlot() == 13 && event.getClick().isLeftClick()) {
                Player player = (Player) event.getWhoClicked();
                String[] parts = currentTitleStripped.split(" - ");
                if (parts.length > 0) {
                    String moderatorName = parts[0].replace("Статистика ", "").trim();
                    plugin.getReportStatsCmd().switchToNextPeriod(player, moderatorName);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        String mainMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getMainMenuTitle().split("%")[0]);
        String controlMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getControlMenuTitle().split("%")[0]);
        String statsMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getReportStatsGuiTitle().split("%")[0]);
        String folderMenuStart = ChatColor.stripColor(plugin.getCfgMgr().getFolderMenuTitle().split("%")[0]);
        String currentTitleStripped = ChatColor.stripColor(title);
        
        if (currentTitleStripped.startsWith(mainMenuStart) ||
            currentTitleStripped.startsWith(folderMenuStart) ||
            currentTitleStripped.startsWith(controlMenuStart) ||
            currentTitleStripped.startsWith(statsMenuStart)) {
            event.setCancelled(true);
        }
    }
}
