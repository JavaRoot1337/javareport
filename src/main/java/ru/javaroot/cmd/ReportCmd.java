package ru.javaroot.cmd;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.cfg.Cfg;
import ru.javaroot.cfg.Msg;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ReportCmd implements BasicCommand {

    public static final String PERM_USE = "reports.use";

    private final Supplier<Cfg> cfgSup;
    private final Supplier<Msg> msgSup;
    private final RepSvc svc;
    private final RepNotice notice;
    private final Exec exec;

    public ReportCmd(
            Supplier<Cfg> cfgSup,
            Supplier<Msg> msgSup,
            RepSvc svc,
            RepNotice notice,
            Exec exec
    ) {
        this.cfgSup = cfgSup;
        this.msgSup = msgSup;
        this.svc = svc;
        this.notice = notice;
        this.exec = exec;
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        Msg msg = msgSup.get();
        if (!(snd instanceof Player p)) {
            msg.send(snd, msg.playerOnly());
            return;
        }
        if (!p.hasPermission(PERM_USE)) {
            msg.send(p, msg.noPerm());
            return;
        }
        if (args.length < 2) {
            msg.send(p, msg.reportUsage());
            return;
        }

        Cfg cfg = cfgSup.get();
        String targetName = args[0];
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            target = Bukkit.getPlayer(targetName);
        }
        if (target == null) {
            msg.send(p, msg.playerNotFound(), Map.of("%reported_player%", targetName));
            return;
        }

        if (p.getUniqueId().equals(target.getUniqueId()) && !cfg.allowSelf()) {
            msg.send(p, msg.selfReport());
            return;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (reason.isEmpty()) {
            msg.send(p, msg.reasonEmpty());
            return;
        }
        if (reason.length() > cfg.maxReasonLen()) {
            msg.send(p, msg.reasonTooLong(), Map.of("%max%", String.valueOf(cfg.maxReasonLen())));
            return;
        }

        long left = svc.cooldowns().remainingSec(p.getUniqueId());
        if (left > 0L) {
            msg.send(p, msg.cooldown(), Map.of("%time_left%", String.valueOf(left)));
            return;
        }

        Location loc = p.getLocation();
        String world = loc.getWorld() != null ? loc.getWorld().getName() : null;
        boolean hasLoc = world != null;
        String resolvedName = target.getName();

        svc.cooldowns().mark(p.getUniqueId(), cfg.cooldownSec());
        svc.create(
                p.getUniqueId(),
                p.getName(),
                target.getUniqueId(),
                resolvedName,
                reason,
                world,
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                hasLoc
        ).thenAccept(saved -> {
            exec.runEntity(p, () -> msgSup.get().send(
                    p,
                    msgSup.get().reportSent(),
                    Map.of("%reported_player%", resolvedName, "%report_id%", String.valueOf(saved.id()))
            ));
            notice.broadcastNew(saved);
        }).exceptionally(ex -> {
            svc.cooldowns().clear(p.getUniqueId());
            exec.runEntity(p, () -> msgSup.get().send(p, msgSup.get().processingError()));
            return null;
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        if (!snd.hasPermission(PERM_USE)) {
            return List.of();
        }
        if (args.length <= 1) {
            String pfx = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "";
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(pfx)) {
                    names.add(p.getName());
                }
            }
            return names;
        }
        if (args.length == 2) {
            String pfx = args[1].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            for (String reason : cfgSup.get().suggestReasons()) {
                if (reason.toLowerCase(Locale.ROOT).startsWith(pfx)) {
                    out.add(reason);
                }
            }
            return out;
        }
        return List.of();
    }
}
