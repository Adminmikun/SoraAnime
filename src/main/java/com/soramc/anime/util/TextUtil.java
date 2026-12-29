package com.soramc.anime.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

public final class TextUtil {

    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    private TextUtil() {
    }

    public static Component color(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        return AMP.deserialize(text).decoration(TextDecoration.ITALIC, false);
    }

    public static void sendActionBar(Player player, String message) {
        if (player != null && player.isOnline()) {
            player.sendActionBar(color(message));
        }
    }

    public static String formatMoney(double value) {
        return String.format("%,.0f$", value);
    }
}
