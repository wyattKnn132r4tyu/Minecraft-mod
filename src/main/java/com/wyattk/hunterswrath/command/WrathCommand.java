package com.wyattk.hunterswrath.command;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /hunterswrath give|reload */
public final class WrathCommand implements CommandExecutor, TabCompleter {

    private static final TextColor EMBER = TextColor.color(0x9E2B2B);
    private static final TextColor ASH = TextColor.color(0xBFBFB8);

    private final HuntersWrathPlugin plugin;

    public WrathCommand(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            usage(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give" -> give(sender, args);
            case "reload" -> reload(sender);
            default -> usage(sender, label);
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (!sender.hasPermission("hunterswrath.give")) {
            sender.sendMessage(Component.text("You lack the permission for that.", NamedTextColor.RED));
            return;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(Component.text("No player named " + args[1] + ".", NamedTextColor.RED));
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(Component.text("Console must name a player: /hunterswrath give <player>",
                    NamedTextColor.RED));
            return;
        }

        ItemStack axe = plugin.wrathItem().create();
        target.getInventory().addItem(axe).values()
                .forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));

        target.sendMessage(Component.text("Hunter's Wrath", EMBER)
                .append(Component.text(" is yours.", ASH)));
        if (!sender.equals(target)) {
            sender.sendMessage(Component.text("Gave Hunter's Wrath to " + target.getName() + ".", ASH));
        }
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("hunterswrath.reload")) {
            sender.sendMessage(Component.text("You lack the permission for that.", NamedTextColor.RED));
            return;
        }
        plugin.reload();
        sender.sendMessage(Component.text("Hunter's Wrath reloaded.", ASH));
    }

    private void usage(CommandSender sender, String label) {
        sender.sendMessage(Component.text("/" + label + " give [player]", ASH));
        sender.sendMessage(Component.text("/" + label + " reload", ASH));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String option : List.of("give", "reload")) {
                if (option.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(option);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(player.getName());
                }
            }
        }
        return out;
    }
}
