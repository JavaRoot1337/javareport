package ru.javaroot.cmd;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.javaroot.ReportsPlugin;

public class ReportsCmd implements CommandExecutor, TabCompleter {
    private final ReportsPlugin plugin;

    public ReportsCmd(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("You must be a player");
            return true;
        }

        Player player = (Player) sender;
        
        if (!player.hasPermission("reports.view")) {
            player.sendMessage(plugin.getCfgMgr().getNoPermissionMessage());
            return true;
        }

        plugin.getReportGui().openReportsMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<>();
    }
}
