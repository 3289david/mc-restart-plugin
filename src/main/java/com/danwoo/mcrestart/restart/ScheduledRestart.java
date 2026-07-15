package com.danwoo.mcrestart.restart;

import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/** Runtime state for the currently-pending restart, if any. */
public class ScheduledRestart {

    public final String reason;
    public final long totalSeconds;
    public final long scheduledAtEpochMillis;
    public final boolean fromPanel;
    public final List<BukkitTask> tasks = new ArrayList<>();

    public ScheduledRestart(String reason, long totalSeconds, boolean fromPanel) {
        this.reason = reason;
        this.totalSeconds = totalSeconds;
        this.scheduledAtEpochMillis = System.currentTimeMillis() + totalSeconds * 1000L;
        this.fromPanel = fromPanel;
    }

    public long secondsRemaining() {
        return Math.max(0, (scheduledAtEpochMillis - System.currentTimeMillis()) / 1000L);
    }

    public void cancelTasks() {
        for (BukkitTask task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }
}
