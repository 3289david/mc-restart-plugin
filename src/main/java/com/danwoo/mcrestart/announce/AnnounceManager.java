package com.danwoo.mcrestart.announce;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.util.ColorUtil;
import com.danwoo.mcrestart.util.TimeUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Broadcasts one message to any combination of chat / action bar / title / Discord / admin-log. */
public class AnnounceManager {

    private final McRestartPlugin plugin;
    private final Map<Integer, BukkitTask> scheduled = new ConcurrentHashMap<>();
    private final Map<Integer, String> scheduledLabels = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(1);

    public AnnounceManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    /** Sends the plain-text announcement to every requested target. */
    public void publish(String message, Set<AnnounceTarget> targets) {
        String colored = ColorUtil.color(plugin.configs().prefix() + message);
        Component component = ColorUtil.component(colored);

        if (targets.contains(AnnounceTarget.CHAT)) {
            Bukkit.broadcast(component);
        }
        if (targets.contains(AnnounceTarget.ACTIONBAR)) {
            Component bar = ColorUtil.component(ColorUtil.color(message));
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.sendActionBar(bar);
            }
        }
        if (targets.contains(AnnounceTarget.TITLE)) {
            showTitle("&e공지", message, 10, 60, 10);
        }
        if (targets.contains(AnnounceTarget.DISCORD)) {
            plugin.getDiscordManager().sendEmbed("announcements",
                    EmbedFactory.simple("📢 서버 공지", ColorUtil.stripColor(message), EmbedFactory.COLOR_INFO));
        }
        if (targets.contains(AnnounceTarget.ADMIN_LOG)) {
            plugin.getDiscordManager().sendEmbed("admin-log",
                    EmbedFactory.simple("📢 공지 발송", ColorUtil.stripColor(message), EmbedFactory.COLOR_INFO));
        }
    }

    public void showTitle(String main, String sub, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        Title title = Title.title(
                ColorUtil.component(ColorUtil.color(main)),
                ColorUtil.component(ColorUtil.color(sub)),
                Title.Times.times(
                        Duration.ofMillis(fadeInTicks * 50L),
                        Duration.ofMillis(stayTicks * 50L),
                        Duration.ofMillis(fadeOutTicks * 50L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(title);
        }
    }

    /** Handles `/announce <message>`: mirrors to Minecraft chat + Discord immediately. */
    public void announceNow(CommandSender sender, String message) {
        publish(message, Set.of(AnnounceTarget.CHAT, AnnounceTarget.DISCORD));
        plugin.getLogger().info("[Announce] " + sender.getName() + ": " + ColorUtil.stripColor(message));
    }

    /** Mirrors a message posted in the Discord announcements channel into Minecraft chat only. */
    public void broadcastFromDiscord(String author, String content) {
        String formatted = "&b[공지] &f" + content + " &7(" + author + ")";
        Bukkit.broadcast(ColorUtil.component(ColorUtil.color(formatted)));
    }

    /** Schedules an announcement to fire after the given delay; returns the schedule id. */
    public int schedule(long delaySeconds, String message, Set<AnnounceTarget> targets) {
        int id = idCounter.getAndIncrement();
        long ticks = delaySeconds * 20L;
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            publish(message, targets);
            scheduled.remove(id);
            scheduledLabels.remove(id);
        }, ticks);
        scheduled.put(id, task);
        scheduledLabels.put(id, message + " (" + TimeUtil.formatKorean(delaySeconds) + " 후)");
        return id;
    }

    public boolean cancel(int id) {
        BukkitTask task = scheduled.remove(id);
        scheduledLabels.remove(id);
        if (task != null) {
            task.cancel();
            return true;
        }
        return false;
    }

    public Map<Integer, String> scheduledAnnouncements() {
        return Map.copyOf(scheduledLabels);
    }

    public void shutdown() {
        scheduled.values().forEach(BukkitTask::cancel);
        scheduled.clear();
        scheduledLabels.clear();
    }
}
