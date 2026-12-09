package ru.javaroot;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.cfg.Cfg;
import ru.javaroot.cfg.Msg;
import ru.javaroot.cmd.ReportCmd;
import ru.javaroot.cmd.ReportStatsCmd;
import ru.javaroot.cmd.ReportSysCmd;
import ru.javaroot.cmd.ReportsCmd;
import ru.javaroot.db.Db;
import ru.javaroot.db.RepRepo;
import ru.javaroot.gui.SafeMenu;
import ru.javaroot.list.MenuList;
import ru.javaroot.plat.sched.Exec;
import ru.javaroot.rep.Cooldowns;
import ru.javaroot.rep.RepNotice;
import ru.javaroot.rep.RepSvc;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.function.LongConsumer;
import java.util.logging.Level;

public final class JavaReports extends JavaPlugin {

    private final Object reloadLock = new Object();
    private volatile Cfg cfg;
    private volatile Msg msg;

    private Exec exec;
    private Db db;
    private RepSvc repSvc;
    private ScheduledTask cleanupTask;

    @Override
    public void onEnable() {
        this.cfg = Cfg.load(this);
        this.msg = Msg.load(this);
        this.exec = new Exec(this);

        File dbFile = new File(getDataFolder(), cfg.dbFile());
        this.db = new Db(dbFile, getLogger());
        try {
            this.db.init();
        } catch (SQLException ex) {
            getLogger().log(Level.SEVERE, "Не удалось инициализировать SQLite базу", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        RepRepo repo = new RepRepo(db);
        this.repSvc = new RepSvc(repo, new Cooldowns(), getLogger());
        try {
            this.repSvc.loadSync();
        } catch (SQLException ex) {
            getLogger().log(Level.SEVERE, "Не удалось загрузить репорты из БД", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        RepNotice notice = new RepNotice(() -> msg, exec, getLogger());
        getServer().getPluginManager().registerEvents(new MenuList(), this);

        ReportCmd reportCmd = new ReportCmd(() -> cfg, () -> msg, repSvc, notice, exec);
        ReportsCmd reportsCmd = new ReportsCmd(repSvc, notice, () -> msg, exec, this::reloadConfigsAsync);
        ReportSysCmd sysCmd = new ReportSysCmd(() -> cfg, () -> msg, repSvc, notice, exec);
        ReportStatsCmd statsCmd = new ReportStatsCmd(repSvc, () -> msg);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var reg = event.registrar();
            reg.register("report", "Отправить репорт на игрока", List.of("rep"), reportCmd);
            reg.register("reports", "Меню репортов и управление плагином", List.of("reps"), reportsCmd);
            reg.register("reportsystem", "Отправить системный репорт", List.of(), sysCmd);
            reg.register("reportstats", "Статистика модератора", List.of(), statsCmd);
        });

        startCleanupTask();
        getLogger().info("JavaReports включён");
    }

    public void reloadConfigsAsync(LongConsumer onDone) {
        long start = System.nanoTime();
        exec.runAsync(() -> {
            synchronized (reloadLock) {
                this.cfg = Cfg.load(this);
                this.msg = Msg.load(this);
                exec.runGlobal(() -> {
                    startCleanupTask();
                    long ms = Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
                    onDone.accept(ms);
                });
            }
        });
    }

    private void startCleanupTask() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        Cfg cur = cfg;
        if (cur.retentionDays() <= 0 || repSvc == null || exec == null) {
            return;
        }
        repSvc.cleanupOld(cur.retentionDays());
        long intervalSec = cur.cleanupIntervalMin() * 60L;
        this.cleanupTask = exec.runAsyncTimer(
                () -> repSvc.cleanupOld(cfg.retentionDays()),
                intervalSec,
                intervalSec
        );
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof SafeMenu && Bukkit.isOwnedByCurrentRegion(p)) {
                p.closeInventory();
            }
        }
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        if (exec != null) {
            exec.cancelAll();
        }
        if (db != null) {
            db.close();
        }
        getLogger().info("JavaReports выключен");
    }
}
