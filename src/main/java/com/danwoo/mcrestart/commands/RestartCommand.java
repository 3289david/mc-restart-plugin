package com.danwoo.mcrestart.commands;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.restart.RestartManager;
import com.danwoo.mcrestart.restart.ScheduledRestart;
import com.danwoo.mcrestart.util.ColorUtil;
import com.danwoo.mcrestart.util.TimeUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RestartCommand implements CommandExecutor, TabCompleter {

    private final McRestartPlugin plugin;

    public RestartCommand(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String prefix = ColorUtil.color(plugin.configs().prefix());

        if (args.length == 0) {
            var active = plugin.getRestartManager().active();
            if (active.isPresent()) {
                ScheduledRestart r = active.get();
                sender.sendMessage(ColorUtil.color(prefix + "&f예약된 재시작: &e" + TimeUtil.formatKorean(r.secondsRemaining())
                        + " &7후 (사유: " + r.reason + ")"));
            } else {
                sender.sendMessage(ColorUtil.color(prefix + "&7예약된 재시작이 없습니다. /restart <시간> [사유] 로 예약하세요."));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("cancel")) {
            RestartManager.ScheduleResult result = plugin.getRestartManager().cancel();
            sender.sendMessage(ColorUtil.color(prefix + switch (result) {
                case CANCELLED -> "&a예약된 재시작을 취소했습니다.";
                case NONE_ACTIVE -> "&7취소할 예약이 없습니다.";
                default -> "&7처리되었습니다.";
            }));
            return true;
        }

        if (args[0].equalsIgnoreCase("reschedule")) {
            if (args.length < 2) {
                sender.sendMessage(ColorUtil.color(prefix + "&c사용법: /restart reschedule <시간>"));
                return true;
            }
            long seconds;
            try {
                seconds = TimeUtil.parseSeconds(args[1]);
            } catch (IllegalArgumentException ex) {
                sender.sendMessage(ColorUtil.color(prefix + "&c잘못된 시간 형식입니다: " + args[1]));
                return true;
            }
            RestartManager.ScheduleResult result = plugin.getRestartManager().reschedule(seconds);
            sender.sendMessage(ColorUtil.color(prefix + switch (result) {
                case RESCHEDULED -> "&a재시작 시간을 " + TimeUtil.formatKorean(seconds) + " 후로 변경했습니다.";
                case NONE_ACTIVE -> "&7변경할 예약이 없습니다. 먼저 /restart <시간> 으로 예약하세요.";
                case ON_COOLDOWN -> "&c너무 자주 변경할 수 없습니다. 잠시 후 다시 시도하세요.";
                default -> "&7처리되었습니다.";
            }));
            return true;
        }

        long seconds;
        try {
            seconds = TimeUtil.parseSeconds(args[0]);
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(ColorUtil.color(prefix + "&c잘못된 시간 형식입니다: " + args[0]));
            return true;
        }
        String reason = args.length > 1
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length))
                : plugin.configs().restartDefaultReason();

        RestartManager.ScheduleResult result = plugin.getRestartManager().schedule(seconds, reason, false);
        sender.sendMessage(ColorUtil.color(prefix + switch (result) {
            case SCHEDULED -> "&a재시작을 " + TimeUtil.formatKorean(seconds) + " 후로 예약했습니다. (사유: " + reason + ")";
            case ALREADY_SCHEDULED -> "&c이미 예약된 재시작이 있습니다. /restart reschedule <시간> 또는 /restart cancel 을 사용하세요.";
            case ON_COOLDOWN -> "&c너무 자주 예약할 수 없습니다. 잠시 후 다시 시도하세요.";
            default -> "&7처리되었습니다.";
        }));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (args.length == 1) {
            return List.of("cancel", "reschedule", "30", "60", "300", "600");
        }
        return List.of();
    }
}
