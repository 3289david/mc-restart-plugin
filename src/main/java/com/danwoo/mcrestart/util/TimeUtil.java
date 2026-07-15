package com.danwoo.mcrestart.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses/formats human-friendly durations ("30", "30s", "5m", "1h30m") used by
 * commands and config values, all normalized to whole seconds.
 */
public final class TimeUtil {

    private static final Pattern TOKEN = Pattern.compile("(\\d+)([dhms]?)", Pattern.CASE_INSENSITIVE);

    private TimeUtil() {
    }

    /** Parses a duration string into seconds. A bare number is treated as seconds. */
    public static long parseSeconds(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("empty duration");
        }
        String trimmed = input.trim();
        if (trimmed.matches("\\d+")) {
            return Long.parseLong(trimmed);
        }
        Matcher matcher = TOKEN.matcher(trimmed);
        long total = 0;
        boolean matchedAny = false;
        while (matcher.find()) {
            matchedAny = true;
            long value = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2).toLowerCase();
            total += switch (unit) {
                case "d" -> value * 86400L;
                case "h" -> value * 3600L;
                case "m" -> value * 60L;
                default -> value;
            };
        }
        if (!matchedAny) {
            throw new IllegalArgumentException("invalid duration: " + input);
        }
        return total;
    }

    /** Formats seconds as a short Korean label, e.g. 90 -> "1분 30초". */
    public static String formatKorean(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0초";
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("시간 ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("분 ");
        }
        if (seconds > 0 || sb.length() == 0) {
            sb.append(seconds).append("초");
        }
        return sb.toString().trim();
    }

    public static String formatClock(long totalSeconds) {
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        if (h > 0) {
            return String.format("%02d:%02d:%02d", h, m, s);
        }
        return String.format("%02d:%02d", m, s);
    }
}
