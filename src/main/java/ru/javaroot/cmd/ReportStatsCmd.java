package ru.javaroot.cmd;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.cfg.Msg;
import ru.javaroot.gui.StatsMenu;
import ru.javaroot.rep.RepSvc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class ReportStatsCmd implements BasicCommand {

    public static final String PERM_STATS = "reports.stats";

    private final RepSvc svc;
    private final Supplier<Msg> msgSup;

    public ReportStatsCmd(RepSvc svc, Supplier<Msg> msgSup) {
        this.svc = svc;
        this.msgSup = msgSup;
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        Msg msg = msgSup.get();
        if (!(snd instanceof Player p)) {
            msg.send(snd, msg.playerOnly());
            return;
        }
        if (!p.hasPermission(PERM_STATS)) {
            msg.send(p, msg.noPerm());
            return;
        }
        if (args.length != 1) {
            msg.send(p, msg.statsUsage());
            return;
        }

        String modName = args[0];
        Player online = Bukkit.getPlayerExact(modName);
        if (online == null) {
            online = Bukkit.getPlayer(modName);
        }

        UUID modId = online != null ? online.getUniqueId() : svc.findKnownModId(modName);
        if (modId == null) {
            msg.send(p, msg.playerNotFound(), Map.of("%reported_player%", modName));
            return;
        }

        String resolvedName = online != null ? online.getName() : modName;
        new StatsMenu(svc, msgSup, modId, resolvedName, "all_time").open(p);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        if (!snd.hasPermission(PERM_STATS) || args.length > 1) {
            return List.of();
        }
        String pfx = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "";
        Set<String> names = new LinkedHashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.add(p.getName());
        }
        names.addAll(svc.knownModerators());

        List<String> out = new ArrayList<>();
        for (String name : names) {
            if (name.toLowerCase(Locale.ROOT).startsWith(pfx)) {
                out.add(name);
            }
        }
        return out;
    }
}
