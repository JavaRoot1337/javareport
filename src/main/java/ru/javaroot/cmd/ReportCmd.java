package ru.javaroot.cmd;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.cfg.CfgMgr;
import ru.javaroot.db.Report;
import ru.javaroot.mgr.CooldownMgr;

public class ReportCmd implements CommandExecutor, TabCompleter {
    private final ReportsPlugin plugin;

    public ReportCmd(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("You must be a player to use this command");
            return true;
        }

        Player player = (Player) sender;
        CfgMgr cfg = plugin.getCfgMgr();

        if (args.length < 2) {
            player.sendMessage(cfg.getReportUsageMessage());
            return true;
        }

        String targetName = args[0];
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Player target = Bukkit.getPlayer(targetName);

        if (target == null) {
            player.sendMessage(cfg.getPlayerNotFoundMessage().replace("%reported_player%", targetName));
            return true;
        }

        if (player.getUniqueId().equals(target.getUniqueId()) && !cfg.isAllowSelfReporting()) {
            player.sendMessage(cfg.getSelfReportErrorMessage());
            return true;
        }

        CooldownMgr cd = plugin.getCooldownMgr();
        if (cd != null && cd.isOnCooldown(player.getUniqueId())) {
            long left = cd.getTimeLeft(player.getUniqueId());
            player.sendMessage(cfg.getCooldownErrorMessage().replace("%time_left%", String.valueOf(left)));
            return true;
        }

        Report report = new Report(
            plugin.getReportMgr().getNextId(),
            player.getUniqueId(),
            player.getName(),
            target.getUniqueId(),
            target.getName(),
            reason
        );

        plugin.getReportMgr().addReport(report);

        if (cd != null) {
            cd.applyCooldown(player.getUniqueId());
        }

        player.sendMessage(cfg.getReportSentMessage().replace("%reported_player%", targetName));

        String bc = cfg.getNewReportBroadcastMessage()
            .replace("%reporter%", player.getName())
            .replace("%reported_player%", targetName)
            .replace("%reason%", reason);
            
        Bukkit.broadcast(bc, "javareports.admin");

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                    list.add(p.getName());
                }
            }
        } else if (args.length >= 2) {
            String lower = args[args.length - 1].toLowerCase();
            if ("чит".startsWith(lower)) list.add("чит");
            if ("прочее".startsWith(lower)) list.add("прочее");
        }
        return list;
    }
}
