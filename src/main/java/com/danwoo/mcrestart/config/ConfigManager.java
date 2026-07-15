package com.danwoo.mcrestart.config;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.announce.AnnounceTarget;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Typed accessors over config.yml so managers don't repeat raw path strings. */
public class ConfigManager {

    private final McRestartPlugin plugin;

    public ConfigManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.reloadConfig();
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public String prefix() {
        return cfg().getString("messages.prefix", "&8[&bMCRestart&8] ");
    }

    // ---------------- discord ----------------
    public boolean discordEnabled() {
        return cfg().getBoolean("discord.enabled", false);
    }

    public String discordToken() {
        return cfg().getString("discord.bot-token", "");
    }

    public String discordGuildId() {
        return cfg().getString("discord.guild-id", "0");
    }

    public String discordChannel(String key) {
        return cfg().getString("discord.channels." + key, "0");
    }

    public String discordOnlinePresence() {
        return cfg().getString("discord.presence.online-text", "{online}/{max} players");
    }

    public String discordMaintenancePresence() {
        return cfg().getString("discord.presence.maintenance-text", "점검 중");
    }

    public String discordCommandPrefix() {
        return cfg().getString("discord.command-prefix", "!");
    }

    public boolean mirrorDiscordAnnouncementsToMinecraft() {
        return cfg().getBoolean("discord.mirror-discord-announcements-to-minecraft", true);
    }

    public boolean mirrorAnnounceCommandToDiscord() {
        return cfg().getBoolean("discord.mirror-minecraft-announce-command-to-discord", true);
    }

    // ---------------- restart ----------------
    public List<Long> restartWarningTimes() {
        List<Long> result = new ArrayList<>();
        for (Integer i : cfg().getIntegerList("restart.warning-times")) {
            result.add(i.longValue());
        }
        return result;
    }

    public Set<AnnounceTarget> restartAnnounceTargets() {
        return parseTargets(cfg().getStringList("restart.announce-targets"));
    }

    public String restartDefaultReason() {
        return cfg().getString("restart.default-reason", "정기 재시작");
    }

    public boolean backupBeforeRestart() {
        return cfg().getBoolean("restart.backup-before-restart", true);
    }

    public List<LocalTime> dailyRestartTimes() {
        List<LocalTime> times = new ArrayList<>();
        for (String s : cfg().getStringList("restart.daily-times")) {
            try {
                times.add(LocalTime.parse(s.trim(), DateTimeFormatter.ofPattern("H:mm")));
            } catch (Exception ex) {
                plugin.getLogger().warning("Invalid restart.daily-times entry: " + s);
            }
        }
        return times;
    }

    public String dailyRestartReason() {
        return cfg().getString("restart.daily-restart-reason", "예약된 자동 재시작");
    }

    public long dailyRestartSecondsBefore() {
        return cfg().getLong("restart.daily-restart-seconds-before", 300);
    }

    public long duplicateGuardSeconds() {
        return cfg().getLong("restart.duplicate-guard-seconds", 5);
    }

    // ---------------- panel interception ----------------
    public boolean panelInterceptionEnabled() {
        return cfg().getBoolean("panel-restart-interception.enabled", true);
    }

    public Set<String> panelInterceptedCommands() {
        Set<String> set = new LinkedHashSet<>();
        for (String s : cfg().getStringList("panel-restart-interception.intercepted-commands")) {
            set.add(s.toLowerCase());
        }
        return set;
    }

    public long panelCountdownSeconds() {
        return cfg().getLong("panel-restart-interception.countdown-seconds", 300);
    }

    public String panelReason() {
        return cfg().getString("panel-restart-interception.reason", "패널 재시작 요청");
    }

    // ---------------- maintenance ----------------
    public String maintenanceMotd() {
        return cfg().getString("maintenance.motd", "&c점검 중입니다");
    }

    public String maintenanceKickMessage() {
        return cfg().getString("maintenance.kick-message", "&c점검 중입니다.");
    }

    public boolean maintenanceAllowOpBypass() {
        return cfg().getBoolean("maintenance.allow-op-bypass", true);
    }

    public String maintenanceIconPath() {
        return cfg().getString("maintenance.server-icon-path", "maintenance-icon.png");
    }

    public String maintenanceTabHeader() {
        return cfg().getString("maintenance.tab-header", "");
    }

    public String maintenanceTabFooter() {
        return cfg().getString("maintenance.tab-footer", "");
    }

    // ---------------- monitor ----------------
    public boolean monitorEnabled() {
        return cfg().getBoolean("monitor.enabled", true);
    }

    public long monitorIntervalSeconds() {
        return cfg().getLong("monitor.check-interval-seconds", 30);
    }

    public double tpsWarning() {
        return cfg().getDouble("monitor.tps-warning-threshold", 18.0);
    }

    public double tpsCritical() {
        return cfg().getDouble("monitor.tps-critical-threshold", 15.0);
    }

    public int ramWarningPercent() {
        return cfg().getInt("monitor.ram-warning-percent", 85);
    }

    public int cpuWarningPercent() {
        return cfg().getInt("monitor.cpu-warning-percent", 90);
    }

    public long alertCooldownSeconds() {
        return cfg().getLong("monitor.alert-cooldown-seconds", 300);
    }

    public boolean autoOptimizeOnCritical() {
        return cfg().getBoolean("monitor.auto-optimize-on-critical", true);
    }

    public int autoOptimizeMaxItemsPerChunk() {
        return cfg().getInt("monitor.auto-optimize-max-items-per-chunk", 40);
    }

    // ---------------- backup ----------------
    public boolean backupEnabled() {
        return cfg().getBoolean("backup.enabled", true);
    }

    public String backupFolder() {
        return cfg().getString("backup.folder", "backups");
    }

    public List<String> backupIncludes() {
        return cfg().getStringList("backup.include");
    }

    public int maxKeptBackups() {
        return cfg().getInt("backup.max-kept-backups", 10);
    }

    // ---------------- github ----------------
    public boolean githubEnabled() {
        return cfg().getBoolean("github.enabled", false);
    }

    public String githubRepo() {
        return cfg().getString("github.repo", "");
    }

    public String githubApiToken() {
        return cfg().getString("github.api-token", "");
    }

    public long githubPollIntervalSeconds() {
        return cfg().getLong("github.poll-interval-seconds", 300);
    }

    public boolean githubWatchReleases() {
        return cfg().getBoolean("github.watch-releases", true);
    }

    public boolean githubWatchCommits() {
        return cfg().getBoolean("github.watch-commits", true);
    }

    public String githubBranch() {
        return cfg().getString("github.branch", "main");
    }

    // ---------------- update-check ----------------
    public boolean updateCheckEnabled() {
        return cfg().getBoolean("update-check.enabled", true);
    }

    public long updateCheckIntervalSeconds() {
        return cfg().getLong("update-check.check-interval-seconds", 21600);
    }

    public boolean updateCheckPaper() {
        return cfg().getBoolean("update-check.check-paper", true);
    }

    public boolean updateCheckPurpur() {
        return cfg().getBoolean("update-check.check-purpur", false);
    }

    public record SpigotPluginEntry(String name, long resourceId) {
    }

    public List<SpigotPluginEntry> spigotPlugins() {
        List<SpigotPluginEntry> entries = new ArrayList<>();
        List<Map<?, ?>> raw = cfg().getMapList("update-check.spigot-plugins");
        for (Map<?, ?> map : raw) {
            Object name = map.get("name");
            Object id = map.get("resource-id");
            if (name != null && id != null) {
                try {
                    entries.add(new SpigotPluginEntry(name.toString(), Long.parseLong(id.toString())));
                } catch (NumberFormatException ignored) {
                    // skip malformed entry
                }
            }
        }
        return entries;
    }

    // ---------------- crash recovery ----------------
    public boolean crashRecoveryEnabled() {
        return cfg().getBoolean("crash-recovery.enabled", true);
    }

    public boolean crashNotifyOnRecovery() {
        return cfg().getBoolean("crash-recovery.notify-on-recovery", true);
    }

    // ---------------- admin log ----------------
    public boolean adminLogEnabled() {
        return cfg().getBoolean("admin-log.enabled", true);
    }

    public boolean adminLogKicks() {
        return cfg().getBoolean("admin-log.log-kicks", true);
    }

    public boolean adminLogGamemodeChanges() {
        return cfg().getBoolean("admin-log.log-gamemode-changes", true);
    }

    public List<String> adminLogCommands() {
        return cfg().getStringList("admin-log.log-commands");
    }

    // ---------------- player activity ----------------
    public boolean playerActivityEnabled() {
        return cfg().getBoolean("player-activity.enabled", true);
    }

    public boolean announceJoinLeaveDiscord() {
        return cfg().getBoolean("player-activity.announce-join-leave-discord", true);
    }

    public String updateCheckerUserAgent() {
        return cfg().getString("update-checker-user-agent", "MCRestartSuite-Plugin");
    }

    private Set<AnnounceTarget> parseTargets(List<String> raw) {
        Set<AnnounceTarget> set = EnumSet.noneOf(AnnounceTarget.class);
        for (String s : raw) {
            try {
                set.add(AnnounceTarget.valueOf(s.trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Unknown announce target: " + s);
            }
        }
        return set;
    }
}
