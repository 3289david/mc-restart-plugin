package com.danwoo.mcrestart.monitor;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.util.ColorUtil;
import com.danwoo.mcrestart.util.TimeUtil;
import com.sun.management.OperatingSystemMXBean;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.Map;

/** Periodically samples TPS/RAM/CPU/players/ping and raises Discord alerts + light auto-optimization. */
public class MonitorManager {

    private final McRestartPlugin plugin;
    private final Map<String, Long> lastAlertMillis = new HashMap<>();
    private BukkitTask task;

    public MonitorManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.configs().monitorEnabled()) {
            return;
        }
        long ticks = plugin.configs().monitorIntervalSeconds() * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, ticks, ticks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }

    private record Snapshot(double tps, double ramUsedMb, double ramMaxMb, double ramPercent,
                             double cpuPercent, int online, int max, long uptimeSeconds) {
    }

    private Snapshot snapshot() {
        double tps = Bukkit.getServer().getTPS()[0];
        Runtime runtime = Runtime.getRuntime();
        double usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024.0 * 1024.0);
        double maxMb = runtime.maxMemory() / (1024.0 * 1024.0);
        double ramPercent = maxMb > 0 ? (usedMb / maxMb) * 100.0 : 0;

        double cpuPercent = -1;
        try {
            OperatingSystemMXBean bean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            double load = bean.getProcessCpuLoad();
            if (load >= 0) {
                cpuPercent = load * 100.0;
            }
        } catch (Exception ignored) {
            // CPU load not available on this JVM/platform; skip.
        }

        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        long uptime = (System.currentTimeMillis() - plugin.getStartTimeMillis()) / 1000L;
        return new Snapshot(tps, usedMb, maxMb, ramPercent, cpuPercent, online, max, uptime);
    }

    private void tick() {
        Snapshot s = snapshot();
        plugin.getDiscordManager().updatePresence(plugin.configs().discordOnlinePresence()
                .replace("{online}", String.valueOf(s.online()))
                .replace("{max}", String.valueOf(s.max())));

        if (s.tps() < plugin.configs().tpsCritical()) {
            alert("TPS", String.format("%.1f", s.tps()), "< " + plugin.configs().tpsCritical());
            if (plugin.configs().autoOptimizeOnCritical()) {
                autoOptimize();
            }
        } else if (s.tps() < plugin.configs().tpsWarning()) {
            alert("TPS", String.format("%.1f", s.tps()), "< " + plugin.configs().tpsWarning());
        }

        if (s.ramPercent() > plugin.configs().ramWarningPercent()) {
            alert("RAM", String.format("%.0f%%", s.ramPercent()), "> " + plugin.configs().ramWarningPercent() + "%");
        }

        if (s.cpuPercent() >= 0 && s.cpuPercent() > plugin.configs().cpuWarningPercent()) {
            alert("CPU", String.format("%.0f%%", s.cpuPercent()), "> " + plugin.configs().cpuWarningPercent() + "%");
        }
    }

    private void alert(String metric, String value, String threshold) {
        long cooldown = plugin.configs().alertCooldownSeconds() * 1000L;
        long now = System.currentTimeMillis();
        Long last = lastAlertMillis.get(metric);
        if (last != null && now - last < cooldown) {
            return;
        }
        lastAlertMillis.put(metric, now);
        plugin.getDiscordManager().sendEmbed("monitor-alerts", EmbedFactory.monitorAlert(metric, value, threshold));
    }

    /** Trims excess ground-item entities per chunk to relieve real lag once TPS is critical. */
    private void autoOptimize() {
        int maxPerChunk = plugin.configs().autoOptimizeMaxItemsPerChunk();
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                Entity[] entities = chunk.getEntities();
                int count = 0;
                for (Entity entity : entities) {
                    if (entity instanceof Item) {
                        count++;
                        if (count > maxPerChunk) {
                            entity.remove();
                            removed++;
                        }
                    }
                }
            }
        }
        if (removed > 0) {
            plugin.getLogger().info("Auto-optimize removed " + removed + " excess item entities.");
            plugin.getDiscordManager().sendEmbed("monitor-alerts",
                    EmbedFactory.autoOptimize("과도한 드롭 아이템 " + removed + "개 정리"));
        }
    }

    public MessageEmbed buildStatusEmbed() {
        Snapshot s = snapshot();
        return EmbedFactory.status(
                String.format("%.1f", s.tps()),
                String.format("%.0f/%.0f MB", s.ramUsedMb(), s.ramMaxMb()),
                s.cpuPercent() >= 0 ? String.format("%.0f%%", s.cpuPercent()) : "N/A",
                TimeUtil.formatKorean(s.uptimeSeconds()),
                s.online(), s.max());
    }

    public void sendStatus(CommandSender sender) {
        Snapshot s = snapshot();
        sender.sendMessage(ColorUtil.color(plugin.configs().prefix() + "&f--- 서버 상태 ---"));
        sender.sendMessage(ColorUtil.color("&7TPS: &f" + String.format("%.1f", s.tps())));
        sender.sendMessage(ColorUtil.color("&7RAM: &f" + String.format("%.0f/%.0f MB (%.0f%%)", s.ramUsedMb(), s.ramMaxMb(), s.ramPercent())));
        sender.sendMessage(ColorUtil.color("&7CPU: &f" + (s.cpuPercent() >= 0 ? String.format("%.0f%%", s.cpuPercent()) : "N/A")));
        sender.sendMessage(ColorUtil.color("&7Uptime: &f" + TimeUtil.formatKorean(s.uptimeSeconds())));
        int avgPing = 0;
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            avgPing += p.getPing();
            count++;
        }
        String pingStr = count > 0 ? String.valueOf(avgPing / count) : "-";
        sender.sendMessage(ColorUtil.color("&7Players: &f" + s.online() + "/" + s.max() + " &7(avg ping " + pingStr + "ms)"));
    }
}
