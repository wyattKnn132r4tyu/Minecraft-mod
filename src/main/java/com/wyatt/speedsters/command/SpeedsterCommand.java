package com.wyatt.speedsters.command;

import com.wyatt.speedsters.SpeedstersPlugin;
import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import com.wyatt.speedsters.util.Msg;
import com.wyatt.speedsters.util.TrailColor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class SpeedsterCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ADMIN_SUBCOMMANDS =
            List.of("give", "take", "tier", "list", "reload");
    private static final List<String> PLAYER_SUBCOMMANDS =
            List.of("help", "info", "trail", "toggle");

    private final SpeedstersPlugin plugin;

    public SpeedsterCommand(SpeedstersPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> sendHelp(sender);
            case "give" -> give(sender, args);
            case "take" -> take(sender, args);
            case "tier" -> tier(sender, args);
            case "info" -> info(sender, args);
            case "trail" -> trail(sender, args);
            case "toggle" -> toggle(sender);
            case "list" -> list(sender);
            case "reload" -> reload(sender);
            default -> Msg.error(sender, "Unknown subcommand. Try /speedster help");
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("⚡ Speedsters", NamedTextColor.GOLD));
        help(sender, "/speedster info [player]", "Show tier, progress and unlocked powers.");
        help(sender, "/speedster trail <colour>", "Change your lightning trail colour.");
        help(sender, "/speedster toggle", "Turn your own powers on or off.");
        if (sender.hasPermission("speedsters.admin")) {
            help(sender, "/speedster give <player> [tier]", "Grant Speed Force powers.");
            help(sender, "/speedster take <player>", "Revoke Speed Force powers.");
            help(sender, "/speedster tier <player> <1-5>", "Set a speedster's tier.");
            help(sender, "/speedster list", "List every speedster on record.");
            help(sender, "/speedster reload", "Reload config.yml.");
        }
        sender.sendMessage(Component.text("Sprint to build charge - every power scales with it.",
                NamedTextColor.DARK_GRAY));
    }

    private void help(CommandSender sender, String usage, String description) {
        sender.sendMessage(Component.text("  " + usage + " ", NamedTextColor.YELLOW)
                .append(Component.text("- " + description, NamedTextColor.GRAY)));
    }

    private void give(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            Msg.error(sender, "Usage: /speedster give <player> [tier]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Msg.error(sender, "Player '" + args[1] + "' is not online.");
            return;
        }
        int tier = 1;
        if (args.length >= 3) {
            Integer parsed = parseTier(sender, args[2]);
            if (parsed == null) {
                return;
            }
            tier = parsed;
        }

        SpeedsterData data = plugin.store().get(target.getUniqueId());
        data.setSpeedster(true);
        data.setPowersEnabled(true);
        data.setTier(tier);
        data.setBurnedOut(false);
        data.setEnergy(plugin.config().energyMax);
        plugin.store().saveAll();

        Msg.success(sender, target.getName() + " is now a tier " + tier + " speedster.");
        Msg.send(target, "The Speed Force is yours. Sprint to build charge.", NamedTextColor.YELLOW);
    }

    private void take(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            Msg.error(sender, "Usage: /speedster take <player>");
            return;
        }
        UUID uuid = resolve(args[1]);
        if (uuid == null) {
            Msg.error(sender, "No player found for '" + args[1] + "'.");
            return;
        }

        SpeedsterData data = plugin.store().get(uuid);
        data.setSpeedster(false);
        plugin.store().saveAll();

        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            plugin.powers().clear(online, data);
            Msg.send(online, "Your connection to the Speed Force is gone.", NamedTextColor.RED);
        }
        Msg.success(sender, "Revoked speedster powers from " + args[1] + ".");
    }

    private void tier(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return;
        }
        if (args.length < 3) {
            Msg.error(sender, "Usage: /speedster tier <player> <1-5>");
            return;
        }
        UUID uuid = resolve(args[1]);
        if (uuid == null) {
            Msg.error(sender, "No player found for '" + args[1] + "'.");
            return;
        }
        Integer tier = parseTier(sender, args[2]);
        if (tier == null) {
            return;
        }

        SpeedsterData data = plugin.store().get(uuid);
        if (!data.isSpeedster()) {
            Msg.error(sender, args[1] + " is not a speedster. Use /speedster give first.");
            return;
        }
        data.setTier(tier);
        plugin.store().saveAll();
        Msg.success(sender, "Set " + args[1] + " to tier " + tier + " ("
                + plugin.config().tierName(tier) + ").");
    }

    private void info(CommandSender sender, String[] args) {
        UUID uuid;
        String name;
        if (args.length >= 2) {
            if (!requireAdmin(sender)) {
                return;
            }
            uuid = resolve(args[1]);
            name = args[1];
            if (uuid == null) {
                Msg.error(sender, "No player found for '" + args[1] + "'.");
                return;
            }
        } else if (sender instanceof Player player) {
            uuid = player.getUniqueId();
            name = player.getName();
        } else {
            Msg.error(sender, "Usage: /speedster info <player>");
            return;
        }

        SpeedsterData data = plugin.store().get(uuid);
        SpeedstersConfig config = plugin.config();
        if (!data.isSpeedster()) {
            Msg.info(sender, name + " has no connection to the Speed Force.");
            return;
        }

        sender.sendMessage(Component.text("⚡ " + name, NamedTextColor.GOLD));
        line(sender, "Tier", data.tier() + " - " + config.tierName(data.tier()));
        line(sender, "Powers", data.isPowersEnabled() ? "enabled" : "disabled");
        line(sender, "Trail", data.trailColor().name().toLowerCase(Locale.ROOT));
        line(sender, "Distance run", String.format("%.0f blocks", data.distanceRun()));
        if (config.progressionEnabled && data.tier() < 5) {
            double needed = config.tierThresholds[data.tier() + 1];
            line(sender, "Next tier", String.format("%.0f / %.0f blocks", data.distanceRun(), needed));
        }
        if (config.energyEnabled) {
            line(sender, "Speed Force", String.format("%.0f / %.0f", Math.max(0.0D, data.energy()), config.energyMax));
        }

        sender.sendMessage(Component.text("  Unlocked:", NamedTextColor.GRAY));
        unlock(sender, data.tier(), config.waterRunTier, config.waterRunEnabled, "Water running");
        unlock(sender, data.tier(), config.wallRunTier, config.wallRunEnabled, "Wall running");
        unlock(sender, data.tier(), config.dashTier, config.dashEnabled,
                "Phase dash (" + config.dashTrigger.name().toLowerCase(Locale.ROOT).replace('_', ' ') + ")");
        unlock(sender, data.tier(), config.noFallTier, config.noFallEnabled, "Fall immunity");
        unlock(sender, data.tier(), config.ceilingRunTier, config.ceilingRunEnabled, "Ceiling running");
    }

    private void unlock(CommandSender sender, int tier, int requiredTier, boolean enabled, String label) {
        if (!enabled) {
            return;
        }
        boolean has = tier >= requiredTier;
        sender.sendMessage(Component.text("    " + (has ? "✔ " : "✘ "), has ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY)
                .append(Component.text(label, has ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY))
                .append(Component.text(has ? "" : " (tier " + requiredTier + ")", NamedTextColor.DARK_GRAY)));
    }

    private void line(CommandSender sender, String key, String value) {
        sender.sendMessage(Component.text("  " + key + ": ", NamedTextColor.GRAY)
                .append(Component.text(value, NamedTextColor.WHITE)));
    }

    private void trail(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Only players can change their trail.");
            return;
        }
        if (!player.hasPermission("speedsters.trail")) {
            Msg.error(sender, "You don't have permission to change your trail.");
            return;
        }
        if (args.length < 2) {
            Msg.error(sender, "Usage: /speedster trail <" + String.join("|", colourNames()) + ">");
            return;
        }
        String requested = args[1].toUpperCase(Locale.ROOT);
        TrailColor colour;
        try {
            colour = TrailColor.valueOf(requested);
        } catch (IllegalArgumentException ex) {
            Msg.error(sender, "Unknown colour. Options: " + String.join(", ", colourNames()));
            return;
        }

        SpeedsterData data = plugin.store().get(player.getUniqueId());
        data.setTrailColor(colour);
        plugin.store().saveAll();
        Msg.success(sender, "Trail colour set to " + colour.name().toLowerCase(Locale.ROOT) + ".");
    }

    private void toggle(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Only players can toggle their own powers.");
            return;
        }
        SpeedsterData data = plugin.store().get(player.getUniqueId());
        if (!data.isSpeedster()) {
            Msg.error(sender, "You aren't a speedster.");
            return;
        }
        data.setPowersEnabled(!data.isPowersEnabled());
        if (!data.isPowersEnabled()) {
            plugin.powers().clear(player, data);
        }
        plugin.store().saveAll();
        Msg.success(sender, "Powers " + (data.isPowersEnabled() ? "enabled" : "disabled") + ".");
    }

    private void list(CommandSender sender) {
        if (!requireAdmin(sender)) {
            return;
        }
        List<String> entries = new ArrayList<>();
        for (SpeedsterData data : plugin.store().all()) {
            if (!data.isSpeedster()) {
                continue;
            }
            OfflinePlayer offline = Bukkit.getOfflinePlayer(data.uuid());
            String name = offline.getName() != null ? offline.getName() : data.uuid().toString();
            entries.add(name + " (T" + data.tier() + ")");
        }
        if (entries.isEmpty()) {
            Msg.info(sender, "There are no speedsters yet.");
            return;
        }
        Msg.info(sender, entries.size() + " speedster(s): " + String.join(", ", entries));
    }

    private void reload(CommandSender sender) {
        if (!requireAdmin(sender)) {
            return;
        }
        plugin.config().reload();
        plugin.powers().rebuildPowers();
        Msg.success(sender, "Configuration reloaded.");
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission("speedsters.admin")) {
            return true;
        }
        Msg.error(sender, "You don't have permission to do that.");
        return false;
    }

    private Integer parseTier(CommandSender sender, String raw) {
        try {
            int tier = Integer.parseInt(raw);
            if (tier < 1 || tier > 5) {
                Msg.error(sender, "Tier must be between 1 and 5.");
                return null;
            }
            return tier;
        } catch (NumberFormatException ex) {
            Msg.error(sender, "'" + raw + "' is not a number.");
            return null;
        }
    }

    /** Online player first, then Paper's cached-profile lookup for offline names. */
    private UUID resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached != null ? cached.getUniqueId() : null;
    }

    private List<String> colourNames() {
        List<String> names = new ArrayList<>();
        for (TrailColor colour : TrailColor.values()) {
            names.add(colour.name().toLowerCase(Locale.ROOT));
        }
        return names;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(PLAYER_SUBCOMMANDS);
            if (sender.hasPermission("speedsters.admin")) {
                options.addAll(ADMIN_SUBCOMMANDS);
            }
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "give", "take", "tier", "info" -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        options.add(player.getName());
                    }
                }
                case "trail" -> options.addAll(colourNames());
                default -> {
                }
            }
        } else if (args.length == 3
                && Arrays.asList("give", "tier").contains(args[0].toLowerCase(Locale.ROOT))) {
            options.addAll(List.of("1", "2", "3", "4", "5"));
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> filtered = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                filtered.add(option);
            }
        }
        return filtered;
    }
}
