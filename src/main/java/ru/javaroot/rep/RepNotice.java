package ru.javaroot.rep;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.javaroot.cfg.Msg;
import ru.javaroot.db.mdl.Report;
import ru.javaroot.db.mdl.ReportStatus;
import ru.javaroot.plat.sched.Exec;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

public final class RepNotice {

    public static final String PERM_VIEW = "reports.view";

    private final Supplier<Msg> msgSup;
    private final Exec exec;
    private final Logger log;

    public RepNotice(Supplier<Msg> msgSup, Exec exec, Logger log) {
        this.msgSup = msgSup;
        this.exec = exec;
        this.log = log;
    }

    public void broadcastNew(Report report) {
        Msg msg = msgSup.get();
        Map<String, String> vars = Map.of(
                "%report_id%", String.valueOf(report.id()),
                "%reporter%", report.reporterName(),
                "%reported_player%", report.reportedName()
        );
        Map<String, String> literalVars = Map.of("%reason%", report.reason());

        log.info(msg.plain(msg.consoleReport(), Map.of(
                "%report_id%", String.valueOf(report.id()),
                "%reporter%", report.reporterName(),
                "%reported_player%", report.reportedName(),
                "%reason%", report.reason()
        )));

        List<String> lines = msg.broadcast();
        if (lines.isEmpty()) {
            return;
        }
        Component[] rendered = new Component[lines.size()];
        for (int i = 0; i < lines.size(); i++) {
            Component line = msg.parse(lines.get(i), vars, literalVars);
            if (i == lines.size() - 1) {
                Component btn = msg.parse("  %primary%[ᴍᴇʜю]", Map.of())
                        .clickEvent(ClickEvent.runCommand("/reports"))
                        .hoverEvent(HoverEvent.showText(msg.parse("%muted%ᴏᴛᴋᴘыᴛь ᴄпиᴄᴏᴋ ᴘᴇпᴏᴘᴛᴏʙ", Map.of())));
                line = line.append(btn);
            }
            rendered[i] = line;
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            exec.runEntity(p, () -> {
                if (!p.isOnline() || !p.hasPermission(PERM_VIEW)) {
                    return;
                }
                for (Component c : rendered) {
                    p.sendMessage(c);
                }
            });
        }
    }

    public void notifyStatus(Report report, ReportStatus status, String modName) {
        Msg msg = msgSup.get();
        if (!msg.notifEnabled() || RepSvc.CONSOLE_ID.equals(report.reporterId())) {
            return;
        }
        String tpl = switch (status) {
            case IN_PROGRESS -> msg.notifProgress();
            case CLOSED -> msg.notifClosed();
            case NEW -> "";
        };
        sendToReporter(report, tpl, modName, msg);
    }

    public void notifyDeleted(Report report, String modName) {
        Msg msg = msgSup.get();
        if (!msg.notifEnabled() || RepSvc.CONSOLE_ID.equals(report.reporterId())) {
            return;
        }
        sendToReporter(report, msg.notifDeleted(), modName, msg);
    }

    private void sendToReporter(Report report, String tpl, String modName, Msg msg) {
        if (tpl == null || tpl.isEmpty()) {
            return;
        }
        Player reporter = Bukkit.getPlayer(report.reporterId());
        if (reporter == null || !reporter.isOnline()) {
            return;
        }
        String mod = modName == null ? msg.unknownValue() : modName;
        Component comp = msg.parse(
                tpl,
                Map.of(
                        "%report_id%", String.valueOf(report.id()),
                        "%moderator%", mod,
                        "%reported_player%", report.reportedName()
                ),
                Map.of("%reason%", report.reason())
        );
        exec.runEntity(reporter, () -> reporter.sendMessage(comp));
    }
}
