package com.danwoo.mcrestart.commands;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.util.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MaintenanceCommand implements CommandExecutor, TabCompleter {

    private final McRestartPlugin plugin;

    public MaintenanceCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String prefix = ColorUtil.color(plugin.configs().prefix());
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            boolean on = plugin.getMaintenanceManager().isEnabled();
            sender.sendMessage(ColorUtil.color(prefix + "&f점검 모드: " + (on ? "&c활성화" : "&a비활성화")));
            return true;
        }
        if (args[0].equalsIgnoreCase("on")) {
            plugin.getMaintenanceManager().setEnabled(true);
            sender.sendMessage(ColorUtil.color(prefix + "&c점검 모드를 활성화했습니다."));
            return true;
        }
        if (args[0].equalsIgnoreCase("off")) {
            plugin.getMaintenanceManager().setEnabled(false);
            sender.sendMessage(ColorUtil.color(prefix + "&a점검 모드를 해제했습니다."));
            return true;
        }
        sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /maintenance <on|off|status>"));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return List.of("on", "off", "status");
        }
        return List.of();
    }
}
