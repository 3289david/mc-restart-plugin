package com.danwoo.mcrestart.listeners;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Mirrors player connects/disconnects into the Discord join-leave channel with a live headcount. */
public class PlayerActivityListener implements Listener {

    private final McRestartPlugin plugin;

    public PlayerActivityListener(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.configs().playerActivityEnabled() || !plugin.configs().announceJoinLeaveDiscord()) {
            return;
        }
        plugin.getDiscordManager().sendEmbed("join-leave",
                EmbedFactory.playerJoin(event.getPlayer().getName(), Bukkit.getOnlinePlayers().size(), Bukkit.getMaxPlayers()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (!plugin.configs().playerActivityEnabled() || !plugin.configs().announceJoinLeaveDiscord()) {
            return;
        }
        plugin.getDiscordManager().sendEmbed("join-leave",
                EmbedFactory.playerLeave(event.getPlayer().getName(), Bukkit.getOnlinePlayers().size() - 1, Bukkit.getMaxPlayers()));
    }
}
