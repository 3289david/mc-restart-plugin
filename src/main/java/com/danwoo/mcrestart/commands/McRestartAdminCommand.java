package com.danwoo.mcrestart.commands;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class McRestartAdminCommand implements CommandExecutor, TabCompleter {

    private final McRestartPlugin plugin;

    public McRestartAdminCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String prefix = ColorUtil.color(plugin.configs().prefix());
        if (args.length == 0) {
            sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /mcrestart <reload|backup>"));
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.configs().reload();
            plugin.getMaintenanceManager().loadIcon();
            sender.sendMessage(ColorUtil.color(prefix + "&a설정을 다시 불러왔습니다."));
            return true;
        }
        if (args[0].equalsIgnoreCase("backup")) {
            sender.sendMessage(ColorUtil.color(prefix + "&7수동 백업을 시작합니다..."));
            plugin.getBackupManager().performBackup(() -> Bukkit.getScheduler().runTask(plugin, () ->
                    sender.sendMessage(ColorUtil.color(prefix + "&a백업이 완료되었습니다."))));
            return true;
        }
        sender.sendMessage(ColorUtil.color(prefix + "&c알 수 없는 하위 명령어입니다."));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "backup");
        }
        return List.of();
    }
}
