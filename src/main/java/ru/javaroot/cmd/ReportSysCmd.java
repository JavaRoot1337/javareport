package ru.javaroot.cmd;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.javaroot.ReportsPlugin;
import ru.javaroot.cfg.CfgMgr;
import ru.javaroot.db.Report;

public class ReportSysCmd implements CommandExecutor, TabCompleter {
    private final ReportsPlugin plugin;

    public ReportSysCmd(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.getCfgMgr().getWrongUsageMessage());
            return true;
        }

        String targetName = args[0];
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        Player target = Bukkit.getPlayer(targetName);
        CfgMgr cfg = plugin.getCfgMgr();

        if (target == null) {
            sender.sendMessage(cfg.getPlayerNotFoundMessage().replace("%reported_player%", targetName));
            return true;
        }

        UUID consoleUUID = new UUID(0L, 0L);
        Report report = new Report(
            plugin.getReportMgr().getNextId(),
            consoleUUID,
            "Консоль",
            target.getUniqueId(),
            target.getName(),
            reason
        );

        plugin.getReportMgr().addReport(report);

        sender.sendMessage(cfg.getReportSentMessage().replace("%reported_player%", targetName));

        String bc = cfg.getNewReportBroadcastMessage()
            .replace("%reporter%", "Консоль")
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
