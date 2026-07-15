package com.danwoo.mcrestart.listeners;

import com.danwoo.mcrestart.McRestartPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerCommandEvent;

/**
 * Catches the console "stop"/"restart" command that a hosting panel (e.g. Pterodactyl)
 * sends when an operator clicks its Restart/Stop button, and converts it into a safe,
 * announced countdown instead of an instant kill.
 */
public class PanelStopListener implements Listener {

    private final McRestartPlugin plugin;

    public PanelStopListener(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onServerCommand(ServerCommandEvent event) {
        if (!plugin.configs().panelInterceptionEnabled()) {
            return;
        }
        String command = event.getCommand().trim().toLowerCase();
        String root = command.split(" ")[0];
        if (plugin.configs().panelInterceptedCommands().contains(root)) {
            event.setCancelled(true);
            plugin.getRestartManager().handlePanelInterception(root);
        }
    }
}
