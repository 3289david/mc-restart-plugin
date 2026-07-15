package com.danwoo.mcrestart.crash;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Detects an unclean previous shutdown (crash/kill) via a marker file that is only removed
 * on a clean onDisable, and reports the crash + recovery to Discord.
 */
public class CrashRecoveryManager {

    private final McRestartPlugin plugin;
    private final File marker;

    public CrashRecoveryManager(McRestartPlugin plugin) {
        this.plugin = plugin;
        this.marker = new File(plugin.getDataFolder(), "running.marker");
    }

    /** Call at the very start of onEnable, before creating a fresh marker. */
    public void checkForCrash() {
        if (!plugin.configs().crashRecoveryEnabled()) {
            return;
        }
        if (marker.exists()) {
            plugin.getLogger().warning("Previous shutdown was not clean - server likely crashed.");
            if (plugin.configs().crashNotifyOnRecovery()) {
                plugin.getDiscordManager().sendEmbed("server-lifecycle", EmbedFactory.crashDetected());
                Bukkit.getScheduler().runTaskLater(plugin,
                        () -> plugin.getDiscordManager().sendEmbed("server-lifecycle", EmbedFactory.crashRecovered()),
                        100L);
            }
        }
        writeMarker();
    }

    private void writeMarker() {
        try {
            if (!plugin.getDataFolder().exists()) {
                //noinspection ResultOfMethodCallIgnored
                plugin.getDataFolder().mkdirs();
            }
            Files.writeString(marker.toPath(), String.valueOf(System.currentTimeMillis()), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not write crash-recovery marker: " + ex.getMessage());
        }
    }

    /** Call from onDisable so the next boot recognizes this as a clean shutdown. */
    public void markCleanShutdown() {
        if (marker.exists() && !marker.delete()) {
            plugin.getLogger().warning("Could not remove crash-recovery marker on shutdown.");
        }
    }
}
