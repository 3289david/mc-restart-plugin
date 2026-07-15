package com.danwoo.mcrestart.commands;

import com.danwoo.mcrestart.McRestartPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class StatusCommand implements CommandExecutor {

    private final McRestartPlugin plugin;

    public StatusCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        plugin.getMonitorManager().sendStatus(sender);
        return true;
    }
}
