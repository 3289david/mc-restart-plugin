package com.danwoo.mcrestart.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public final class ColorUtil {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private ColorUtil() {
    }

    public static String color(String input) {
        if (input == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static Component component(String input) {
        return LEGACY.deserialize(input == null ? "" : input);
    }

    /** Strips Minecraft/legacy color codes, useful before forwarding text to Discord. */
    public static String stripColor(String input) {
        if (input == null) {
            return "";
        }
        return ChatColor.stripColor(color(input));
    }
}
