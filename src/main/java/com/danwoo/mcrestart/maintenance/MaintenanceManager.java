package com.danwoo.mcrestart.maintenance;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.util.CachedServerIcon;

import java.io.File;
import java.util.UUID;
import javax.imageio.ImageIO;

/** Real maintenance mode: blocks new joins, and overrides MOTD/tab/server icon while active. */
public class MaintenanceManager implements Listener {

    private final McRestartPlugin plugin;
    private boolean enabled = false;
    private CachedServerIcon cachedIcon;

    public MaintenanceManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        this.enabled = on;
        if (on) {
            String header = ColorUtil.color(plugin.configs().maintenanceTabHeader());
            String footer = ColorUtil.color(plugin.configs().maintenanceTabFooter());
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.sendPlayerListHeaderAndFooter(ColorUtil.component(header), ColorUtil.component(footer));
            }
            plugin.getDiscordManager().updatePresence(plugin.configs().discordMaintenancePresence());
        } else {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.sendPlayerListHeaderAndFooter(net.kyori.adventure.text.Component.empty(),
                        net.kyori.adventure.text.Component.empty());
            }
            plugin.getDiscordManager().updatePresence(onlinePresenceText());
        }
        plugin.getDiscordManager().sendEmbed("announcements", EmbedFactory.maintenance(on));
        plugin.getDiscordManager().sendEmbed("admin-log", EmbedFactory.maintenance(on));
    }

    private String onlinePresenceText() {
        return plugin.configs().discordOnlinePresence()
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()));
    }

    public void loadIcon() {
        String path = plugin.configs().maintenanceIconPath();
        File iconFile = new File(plugin.getDataFolder(), path);
        if (!iconFile.exists() && path.equals("maintenance-icon.png") && plugin.getResource(path) != null) {
            // Extract the bundled default icon so this works out of the box with no user artwork.
            plugin.saveResource(path, false);
        }
        if (!iconFile.exists()) {
            cachedIcon = null;
            return;
        }
        try {
            cachedIcon = Bukkit.loadServerIcon(ImageIO.read(iconFile));
        } catch (Exception ex) {
            plugin.getLogger().warning("Could not load maintenance server icon: " + ex.getMessage());
            cachedIcon = null;
        }
    }

    @EventHandler
    public void onPing(ServerListPingEvent event) {
        if (!enabled) {
            return;
        }
        event.setMotd(ColorUtil.color(plugin.configs().maintenanceMotd()));
        if (cachedIcon != null) {
            event.setServerIcon(cachedIcon);
        }
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!enabled) {
            return;
        }
        if (hasBypass(event.getUniqueId())) {
            return;
        }
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                ColorUtil.component(ColorUtil.color(plugin.configs().maintenanceKickMessage())));
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent event) {
        if (!enabled) {
            return;
        }
        if (hasBypass(event.getPlayer().getUniqueId())) {
            return;
        }
        event.disallow(PlayerLoginEvent.Result.KICK_OTHER,
                ColorUtil.component(ColorUtil.color(plugin.configs().maintenanceKickMessage())));
    }

    private boolean hasBypass(UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            if (online.hasPermission("mcrestart.maintenance.bypass")) {
                return true;
            }
            return plugin.configs().maintenanceAllowOpBypass() && online.isOp();
        }
        org.bukkit.OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        return plugin.configs().maintenanceAllowOpBypass() && offline.isOp();
    }
}
