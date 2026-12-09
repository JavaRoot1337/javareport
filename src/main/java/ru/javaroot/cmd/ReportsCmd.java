package ru.javaroot.cmd;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.gui.ReportsMenu;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

public final class ReportsCmd implements BasicCommand {

    public static final String PERM_VIEW = "reports.view";
    public static final String PERM_ADMIN = "reports.admin";

    private final RepSvc svc;
    private final RepNotice notice;
    private final Supplier<Msg> msgSup;
    private final Exec exec;
    private final Consumer<LongConsumer> reloader;

    public ReportsCmd(
            RepSvc svc,
            RepNotice notice,
            Supplier<Msg> msgSup,
            Exec exec,
            Consumer<LongConsumer> reloader
    ) {
        this.svc = svc;
        this.notice = notice;
        this.msgSup = msgSup;
        this.exec = exec;
        this.reloader = reloader;
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        Msg msg = msgSup.get();

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!snd.hasPermission(PERM_ADMIN)) {
                msg.send(snd, msg.noPerm());
                return;
            }
            reloader.accept(ms -> exec.runForSnd(snd, () -> {
                if (snd instanceof Player p && !p.isOnline()) {
                    return;
                }
                Msg updated = msgSup.get();
                updated.send(snd, updated.reloaded(), Map.of("%ms%", String.valueOf(ms)));
            }));
            return;
        }

        if (!(snd instanceof Player p)) {
            msg.send(snd, msg.playerOnly());
            return;
        }
        if (!p.hasPermission(PERM_VIEW)) {
            msg.send(p, msg.noPerm());
            return;
        }
        new ReportsMenu(svc, notice, msgSup, exec, 1, ReportStatus.NEW).open(p);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        CommandSender snd = stack.getSender();
        if (args.length <= 1 && snd.hasPermission(PERM_ADMIN)) {
            String pfx = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "";
            if ("reload".startsWith(pfx)) {
                return List.of("reload");
            }
        }
        return List.of();
    }
}
