package com.danwoo.mcrestart.adminlog;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.util.ColorUtil;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.List;

/**
 * Logs sensitive admin activity to the Discord admin-log channel: real events where Bukkit
 * exposes them (kicks, gamemode changes), and command interception for everything vanilla/Bukkit
 * doesn't fire a dedicated event for (ban, op, whitelist, time, world management, ...).
 */
public class AdminLogManager implements Listener {

    private final McRestartPlugin plugin;

    public AdminLogManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onKick(PlayerKickEvent event) {
        if (!plugin.configs().adminLogEnabled() || !plugin.configs().adminLogKicks()) {
            return;
        }
        String reason = ColorUtil.stripColor(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                .plainText().serialize(event.reason()));
        plugin.getDiscordManager().sendEmbed("admin-log",
                EmbedFactory.adminLog("킥", "-", event.getPlayer().getName() + " (" + reason + ")"));
    }

    @EventHandler
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        if (!plugin.configs().adminLogEnabled() || !plugin.configs().adminLogGamemodeChanges()) {
            return;
        }
        plugin.getDiscordManager().sendEmbed("admin-log",
                EmbedFactory.adminLog("게임모드 변경", event.getPlayer().getName(),
                        "-> " + event.getNewGameMode().name()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.configs().adminLogEnabled()) {
            return;
        }
        String command = event.getMessage().substring(1);
        if (matches(command)) {
            plugin.getDiscordManager().sendEmbed("admin-log",
                    EmbedFactory.adminLog("/" + command.split(" ")[0], event.getPlayer().getName(), command));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (!plugin.configs().adminLogEnabled()) {
            return;
        }
        String command = event.getCommand();
        String root = command.split(" ")[0].toLowerCase();
        if (plugin.configs().panelInterceptedCommands().contains(root)) {
            return; // already reported by RestartManager's panel-interception flow
        }
        if (matches(command)) {
            plugin.getDiscordManager().sendEmbed("admin-log",
                    EmbedFactory.adminLog("/" + root, "CONSOLE", command));
        }
    }

    private boolean matches(String fullCommand) {
        String lower = fullCommand.toLowerCase();
        String root = lower.split(" ")[0];
        List<String> patterns = plugin.configs().adminLogCommands();
        for (String pattern : patterns) {
            String p = pattern.toLowerCase();
            if (p.contains(" ")) {
                if (lower.startsWith(p)) {
                    return true;
                }
            } else if (root.equals(p) || root.endsWith(":" + p)) {
                return true;
            }
        }
        return false;
    }
}
