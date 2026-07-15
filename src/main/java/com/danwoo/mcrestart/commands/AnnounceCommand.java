package com.danwoo.mcrestart.commands;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.announce.AnnounceTarget;
import com.danwoo.mcrestart.util.ColorUtil;
import com.danwoo.mcrestart.util.TimeUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AnnounceCommand implements CommandExecutor, TabCompleter {

    private final McRestartPlugin plugin;

    public AnnounceCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String prefix = ColorUtil.color(plugin.configs().prefix());
        if (args.length == 0) {
            sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /announce <메시지> | schedule <시간> <메시지> | cancel <id> | list"));
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            Map<Integer, String> scheduled = plugin.getAnnounceManager().scheduledAnnouncements();
            if (scheduled.isEmpty()) {
                sender.sendMessage(ColorUtil.color(prefix + "&7예약된 공지가 없습니다."));
            } else {
                scheduled.forEach((id, label2) -> sender.sendMessage(ColorUtil.color(prefix + "&e#" + id + " &7" + label2)));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("cancel")) {
            if (args.length < 2) {
                sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /announce cancel <id>"));
                return true;
            }
            try {
                int id = Integer.parseInt(args[1]);
                boolean cancelled = plugin.getAnnounceManager().cancel(id);
                sender.sendMessage(ColorUtil.color(prefix + (cancelled ? "&a예약된 공지를 취소했습니다." : "&7해당 id의 예약을 찾을 수 없습니다.")));
            } catch (NumberFormatException ex) {
                sender.sendMessage(ColorUtil.color(prefix + "&cid는 숫자여야 합니다."));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("schedule")) {
            if (args.length < 3) {
                sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /announce schedule <시간> <메시지>"));
                return true;
            }
            long seconds;
            try {
                seconds = TimeUtil.parseSeconds(args[1]);
            } catch (IllegalArgumentException ex) {
                sender.sendMessage(ColorUtil.color(prefix + "&c잘못된 시간 형식입니다: " + args[1]));
                return true;
            }
            String message = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            int id = plugin.getAnnounceManager().schedule(seconds, message, Set.of(AnnounceTarget.CHAT, AnnounceTarget.DISCORD));
            sender.sendMessage(ColorUtil.color(prefix + "&a공지를 " + TimeUtil.formatKorean(seconds) + " 후 발송하도록 예약했습니다. &7(#" + id + ")"));
            return true;
        }

        String message = String.join(" ", args);
        plugin.getAnnounceManager().announceNow(sender, message);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return List.of("schedule", "cancel", "list");
        }
        return List.of();
    }
}
