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

public class GithubCommand implements CommandExecutor, TabCompleter {

    private final McRestartPlugin plugin;

    public GithubCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String prefix = ColorUtil.color(plugin.configs().prefix());
        if (!plugin.configs().githubEnabled()) {
            sender.sendMessage(ColorUtil.color(prefix + "&7GitHub 연동이 비활성화되어 있습니다. config.yml의 github.enabled를 켜주세요."));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("check")) {
            plugin.getGithubManager().forceCheck();
            sender.sendMessage(ColorUtil.color(prefix + "&7GitHub 확인을 시작합니다..."));
            return true;
        }
        sender.sendMessage(ColorUtil.color(prefix + "&f최신 릴리즈: &e" + plugin.getGithubManager().lastReleaseSummary()));
        sender.sendMessage(ColorUtil.color(prefix + "&f최근 커밋:\n&7" + plugin.getGithubManager().lastCommitsSummary()));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return List.of("check");
        }
        return List.of();
    }
}
