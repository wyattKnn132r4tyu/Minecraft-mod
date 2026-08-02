package com.wyatt.speedsters.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;

/** Small helper so every message shares one look. */
public final class Msg {

    public static final Component PREFIX = Component.text("⚡ ", NamedTextColor.YELLOW)
            .append(Component.text("Speedsters ", NamedTextColor.GOLD))
            .append(Component.text("» ", NamedTextColor.DARK_GRAY));

    private Msg() {
    }

    public static void send(CommandSender sender, String text, TextColor color) {
        sender.sendMessage(PREFIX.append(Component.text(text, color)));
    }

    public static void info(CommandSender sender, String text) {
        send(sender, text, NamedTextColor.GRAY);
    }

    public static void success(CommandSender sender, String text) {
        send(sender, text, NamedTextColor.GREEN);
    }

    public static void error(CommandSender sender, String text) {
        send(sender, text, NamedTextColor.RED);
    }
}
