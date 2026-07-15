package com.danwoo.mcrestart.restart;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.announce.AnnounceTarget;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.scheduler.BukkitTask;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Schedules, reschedules and executes server restarts, including the daily automatic ones. */
public class RestartManager {

    public enum ScheduleResult {SCHEDULED, ALREADY_SCHEDULED, ON_COOLDOWN, NONE_ACTIVE, RESCHEDULED, CANCELLED}

    private final McRestartPlugin plugin;
    private ScheduledRestart active;
    private long lastActionMillis = 0L;
    private LocalDateTime lastDailyTrigger;
    private BukkitTask dailyCheckTask;
    private boolean shuttingDown = false;

    public RestartManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        dailyCheckTask = Bukkit.getScheduler().runTaskTimer(plugin, this::checkDailySchedule, 200L, 400L);
    }

    public void stop() {
        if (dailyCheckTask != null) {
            dailyCheckTask.cancel();
        }
        if (active != null) {
            active.cancelTasks();
        }
    }

    public Optional<ScheduledRestart> active() {
        return Optional.ofNullable(active);
    }

    private boolean onCooldown() {
        long guard = plugin.configs().duplicateGuardSeconds() * 1000L;
        return System.currentTimeMillis() - lastActionMillis < guard;
    }

    public synchronized ScheduleResult schedule(long seconds, String reason, boolean fromPanel) {
        if (onCooldown()) {
            return ScheduleResult.ON_COOLDOWN;
        }
        if (active != null) {
            return ScheduleResult.ALREADY_SCHEDULED;
        }
        active = new ScheduledRestart(reason, seconds, fromPanel);
        lastActionMillis = System.currentTimeMillis();
        scheduleWarningTasks(active);
        plugin.getDiscordManager().sendEmbed("admin-log", EmbedFactory.restartScheduled(reason, seconds));
        return ScheduleResult.SCHEDULED;
    }

    public synchronized ScheduleResult reschedule(long newSeconds) {
        if (onCooldown()) {
            return ScheduleResult.ON_COOLDOWN;
        }
        if (active == null) {
            return ScheduleResult.NONE_ACTIVE;
        }
        active.cancelTasks();
        String reason = active.reason;
        boolean fromPanel = active.fromPanel;
        active = new ScheduledRestart(reason, newSeconds, fromPanel);
        lastActionMillis = System.currentTimeMillis();
        scheduleWarningTasks(active);
        plugin.getDiscordManager().sendEmbed("admin-log", EmbedFactory.restartScheduled(reason, newSeconds));
        return ScheduleResult.RESCHEDULED;
    }

    public synchronized ScheduleResult cancel() {
        if (active == null) {
            return ScheduleResult.NONE_ACTIVE;
        }
        active.cancelTasks();
        active = null;
        lastActionMillis = System.currentTimeMillis();
        plugin.getAnnounceManager().publish("예정된 재시작이 취소되었습니다.", plugin.configs().restartAnnounceTargets());
        plugin.getDiscordManager().sendEmbed("admin-log", EmbedFactory.restartCancelled());
        return ScheduleResult.CANCELLED;
    }

    private void scheduleWarningTasks(ScheduledRestart restart) {
        Set<AnnounceTarget> targets = plugin.configs().restartAnnounceTargets();
        for (Long warning : plugin.configs().restartWarningTimes()) {
            if (warning >= restart.totalSeconds) {
                continue;
            }
            long delaySeconds = restart.totalSeconds - warning;
            long ticks = delaySeconds * 20L;
            BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> announceWarning(restart, warning, targets), ticks);
            restart.tasks.add(task);
        }
        BukkitTask finalTask = Bukkit.getScheduler().runTaskLater(plugin, () -> executeRestart(restart), restart.totalSeconds * 20L);
        restart.tasks.add(finalTask);
    }

    private void announceWarning(ScheduledRestart restart, long secondsLeft, Set<AnnounceTarget> targets) {
        String message = restart.reason + " - " + TimeUtil.formatKorean(secondsLeft) + " 후 서버가 재시작됩니다.";
        plugin.getAnnounceManager().publish(message, targets);
        if (targets.contains(AnnounceTarget.TITLE)) {
            plugin.getAnnounceManager().showTitle("&c재시작까지", TimeUtil.formatKorean(secondsLeft), 5, 40, 5);
        }
    }

    private void executeRestart(ScheduledRestart restart) {
        if (shuttingDown) {
            return;
        }
        shuttingDown = true;
        Set<AnnounceTarget> targets = plugin.configs().restartAnnounceTargets();
        plugin.getAnnounceManager().publish(restart.reason + " - 지금 서버가 재시작됩니다!", targets);
        plugin.getDiscordManager().sendEmbedBlocking("server-lifecycle", EmbedFactory.serverStop(restart.reason, "MCRestartSuite"));
        plugin.setShutdownAnnounced(true);

        Runnable doShutdown = () -> {
            active = null;
            Bukkit.shutdown();
        };

        if (plugin.configs().backupBeforeRestart() && plugin.configs().backupEnabled()) {
            plugin.getBackupManager().performBackup(() -> Bukkit.getScheduler().runTask(plugin, doShutdown));
        } else {
            doShutdown.run();
        }
    }

    /** Invoked when the panel's console "stop"/"restart" command is intercepted. */
    public synchronized void handlePanelInterception(String command) {
        if (active != null) {
            if (active.fromPanel) {
                // Operator issued the command again: honor it as "stop right now".
                plugin.getLogger().info("Panel command received again while already counting down; stopping immediately.");
                active.cancelTasks();
                executeRestart(active);
            }
            return;
        }
        long countdown = plugin.configs().panelCountdownSeconds();
        String reason = plugin.configs().panelReason();
        plugin.getLogger().info("Intercepted panel '" + command + "' command; scheduling a safe " + countdown + "s restart instead.");
        schedule(countdown, reason, true);
    }

    private void checkDailySchedule() {
        if (active != null) {
            return;
        }
        LocalTime now = LocalTime.now().withSecond(0).withNano(0);
        List<LocalTime> times = plugin.configs().dailyRestartTimes();
        for (LocalTime t : times) {
            if (t.equals(now)) {
                if (lastDailyTrigger != null && java.time.Duration.between(lastDailyTrigger, LocalDateTime.now()).toMinutes() < 1) {
                    return;
                }
                lastDailyTrigger = LocalDateTime.now();
                schedule(plugin.configs().dailyRestartSecondsBefore(), plugin.configs().dailyRestartReason(), false);
                return;
            }
        }
    }

}
