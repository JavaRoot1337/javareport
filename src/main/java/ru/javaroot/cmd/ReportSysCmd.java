package ru.javaroot.cmd;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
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

public final class ReportSysCmd implements BasicCommand {

    public static final String PERM_SYSTEM = "reports.system";

    private final Supplier<Cfg> cfgSup;
    private final Supplier<Msg> msgSup;
    private final RepSvc svc;
    private final RepNotice notice;
    private final Exec exec;

    public ReportSysCmd(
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
        if (!snd.hasPermission(PERM_SYSTEM)) {
            msg.send(snd, msg.noPerm());
            return;
        }
        if (args.length < 2) {
            msg.send(snd, msg.sysUsage());
            return;
        }

        String targetName = args[0];
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            target = Bukkit.getPlayer(targetName);
        }
        if (target == null) {
            msg.send(snd, msg.playerNotFound(), Map.of("%reported_player%", targetName));
            return;
        }

        Cfg cfg = cfgSup.get();
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (reason.isEmpty()) {
            msg.send(snd, msg.reasonEmpty());
            return;
        }
        if (reason.length() > cfg.maxReasonLen()) {
            msg.send(snd, msg.reasonTooLong(), Map.of("%max%", String.valueOf(cfg.maxReasonLen())));
            return;
        }

        String resolvedName = target.getName();
        svc.create(
                RepSvc.CONSOLE_ID,
                RepSvc.CONSOLE_NAME,
                target.getUniqueId(),
                resolvedName,
                reason,
                null,
                0.0,
                0.0,
                0.0,
                false
        ).thenAccept(saved -> {
            exec.runForSnd(snd, () -> msgSup.get().send(
                    snd,
                    msgSup.get().reportSent(),
                    Map.of("%reported_player%", resolvedName, "%report_id%", String.valueOf(saved.id()))
            ));
            notice.broadcastNew(saved);
        }).exceptionally(ex -> {
            exec.runForSnd(snd, () -> msgSup.get().send(snd, msgSup.get().processingError()));
            return null;
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        if (!snd.hasPermission(PERM_SYSTEM)) {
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
