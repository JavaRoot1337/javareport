package ru.javaroot.plat.sched;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public final class Exec {

    private final Plugin plug;

    public Exec(Plugin plug) {
        this.plug = plug;
    }

    public void runEntity(Entity ent, Runnable task) {
        runEntity(ent, task, null);
    }

    public void runEntity(Entity ent, Runnable task, Runnable retired) {
        if (!plug.isEnabled()) {
            if (retired != null) {
                retired.run();
            }
            return;
        }
        try {
            if (ent.getScheduler().run(plug, t -> {
                if (plug.isEnabled()) {
                    task.run();
                }
            }, retired) == null && retired != null) {
                retired.run();
            }
        } catch (RejectedExecutionException | IllegalStateException ex) {
            if (retired != null) {
                retired.run();
            }
        }
    }

    public void runRegion(Location loc, Runnable task) {
        if (!plug.isEnabled()) {
            return;
        }
        try {
            Bukkit.getRegionScheduler().run(plug, loc, t -> {
                if (plug.isEnabled()) {
                    task.run();
                }
            });
        } catch (RejectedExecutionException | IllegalStateException ignored) {
        }
    }

    public void runGlobal(Runnable task) {
        if (!plug.isEnabled()) {
            return;
        }
        try {
            Bukkit.getGlobalRegionScheduler().run(plug, t -> {
                if (plug.isEnabled()) {
                    task.run();
                }
            });
        } catch (RejectedExecutionException | IllegalStateException ignored) {
        }
    }

    public void runForSnd(CommandSender snd, Runnable task) {
        if (snd instanceof Player p) {
            runEntity(p, task);
        } else {
            runGlobal(task);
        }
    }

    public void runAsync(Runnable task) {
        if (!plug.isEnabled()) {
            return;
        }
        try {
            Bukkit.getAsyncScheduler().runNow(plug, t -> task.run());
        } catch (RejectedExecutionException | IllegalStateException ignored) {
        }
    }

    public ScheduledTask runAsyncTimer(Runnable task, long delaySec, long periodSec) {
        if (!plug.isEnabled()) {
            return null;
        }
        long safeDelay = Math.max(1L, delaySec);
        long safePeriod = Math.max(1L, periodSec);
        try {
            return Bukkit.getAsyncScheduler().runAtFixedRate(
                    plug, t -> {
                        if (plug.isEnabled()) {
                            task.run();
                        }
                    }, safeDelay, safePeriod, TimeUnit.SECONDS
            );
        } catch (RejectedExecutionException | IllegalStateException ex) {
            return null;
        }
    }

    public void cancelAll() {
        Bukkit.getAsyncScheduler().cancelTasks(plug);
        Bukkit.getGlobalRegionScheduler().cancelTasks(plug);
    }
}
