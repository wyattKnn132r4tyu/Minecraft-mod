package com.wyattk.hunterswrath.task;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.WrathItem;
import com.wyattk.hunterswrath.fx.Flicker;
import com.wyattk.hunterswrath.fx.Fx;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * The passive aura, the Ruin readout and the ambient Darkness pressure.
 *
 * <p>Everything the weapon emits while simply being held lives here: hard edged
 * square bursts that snap into existence around the limbs and flicker out, black
 * with the occasional off-white fragment, dimmed while abilities recharge and
 * heavier as Ruin builds.
 */
public final class AuraTask extends BukkitRunnable {

    private static final TextColor RUIN_FULL = TextColor.color(0xC4C4BC);
    private static final TextColor RUIN_EMPTY = TextColor.color(0x3A3A3A);
    private static final TextColor RUIN_READY = TextColor.color(0xB03030);

    private final HuntersWrathPlugin plugin;
    private long tick;

    public AuraTask(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        tick++;
        Settings settings = plugin.settings();

        if (tick % 2 == 0) {
            plugin.marks().tick();
        }
        if (tick % 10 == 0) {
            plugin.ruin().tickDecay(Bukkit::getPlayer);
        }

        boolean auraFrame = tick % settings.auraPeriod == 0;
        boolean darknessFrame = tick % settings.auraDarknessPeriod == 0;
        boolean readoutFrame = tick % 5 == 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!WrathItem.isHolding(player)) {
                continue;
            }
            int stacks = plugin.ruin().stacks(player.getUniqueId());
            double dim = 1.0D - 0.6D * plugin.cooldowns().heaviestCooldownFraction(player.getUniqueId());
            double weight = 1.0D + stacks * 0.32D;

            if (auraFrame) {
                emitAura(player, settings, dim, weight, stacks);
            }
            if (darknessFrame) {
                Flicker.nearby(player.getLocation(), player, settings.auraDarknessRadius,
                        settings.auraDarknessChance * dim, settings.auraDarknessDuration);
            }
            if (readoutFrame && settings.ruinActionBar && !plugin.isNotifying(player.getUniqueId())) {
                player.sendActionBar(ruinBar(stacks, plugin.ruin().maxStacks()));
            }
        }
    }

    private void emitAura(Player player, Settings settings, double dim, double weight, int stacks) {
        int bursts = Math.max(1, (int) Math.round(settings.auraSquaresPerTick * weight * dim));
        for (int i = 0; i < bursts; i++) {
            Location point = bodyPoint(player);
            boolean dark = Fx.chance(settings.auraBlackChance);
            Color color = dark ? settings.black : settings.offWhite;
            float size = (float) ((dark ? settings.auraBaseSize : settings.auraBaseSize * 0.8D)
                    * (0.85D + weight * 0.25D) * (0.6D + 0.4D * dim));
            double half = Fx.random(0.08D, 0.2D) * weight;
            Vector drift = Fx.chance(settings.auraFallChance)
                    ? new Vector(Fx.random(-0.03D, 0.03D), Fx.random(-0.22D, -0.06D), Fx.random(-0.03D, 0.03D))
                    : null;
            Fx.square(point, half, color, size, 3, drift);
        }

        // Loose fragments breaking away from the axe itself.
        if (Fx.chance(0.55D * dim)) {
            Location hand = player.getEyeLocation().subtract(0.0D, 0.45D, 0.0D)
                    .add(player.getLocation().getDirection().multiply(0.45D));
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(hand.add(Fx.random(-0.2D, 0.2D), Fx.random(-0.2D, 0.2D), Fx.random(-0.2D, 0.2D)),
                    dark ? settings.black : settings.offWhite, dark ? 1.1F : 0.8F,
                    new Vector(0.0D, Fx.random(-0.14D, -0.02D), 0.0D));
        }

        // Fully charged: the aura turns unstable and flashes black / warm-white.
        if (stacks >= plugin.ruin().maxStacks()) {
            boolean flash = (tick / settings.auraPeriod) % 2 == 0;
            Location core = player.getLocation().add(0.0D, 1.0D, 0.0D);
            Fx.square(core, Fx.random(0.55D, 0.95D), flash ? settings.black : settings.warmWhite,
                    flash ? 2.0F : 1.5F, 5, null);
            for (int i = 0; i < 5; i++) {
                Fx.dust(core.clone().add(Fx.random(-0.7D, 0.7D), Fx.random(-0.9D, 0.8D), Fx.random(-0.7D, 0.7D)),
                        flash ? settings.warmWhite : settings.black, 1.6F,
                        new Vector(0.0D, Fx.random(-0.2D, 0.05D), 0.0D));
            }
        }
    }

    /** Picks a point weighted toward the arms, shoulders and legs. */
    private Location bodyPoint(Player player) {
        Location base = player.getLocation();
        double roll = Math.random();
        if (roll < 0.45D) {
            // Shoulders and arms.
            double angle = Fx.random(0.0D, Math.PI * 2.0D);
            double radius = Fx.random(0.38D, 0.62D);
            return base.clone().add(Math.cos(angle) * radius, Fx.random(1.05D, 1.55D), Math.sin(angle) * radius);
        }
        if (roll < 0.8D) {
            // Legs.
            double angle = Fx.random(0.0D, Math.PI * 2.0D);
            double radius = Fx.random(0.1D, 0.3D);
            return base.clone().add(Math.cos(angle) * radius, Fx.random(0.05D, 0.75D), Math.sin(angle) * radius);
        }
        // Torso.
        return base.clone().add(Fx.random(-0.35D, 0.35D), Fx.random(0.8D, 1.2D), Fx.random(-0.35D, 0.35D));
    }

    private Component ruinBar(int stacks, int max) {
        if (stacks >= max) {
            return Component.text("BLOODLUST READY", RUIN_READY)
                    .append(Component.text("  ", NamedTextColor.DARK_GRAY))
                    .append(Component.text("▮".repeat(max), RUIN_READY));
        }
        Component bar = Component.text("RUIN ", RUIN_EMPTY);
        return bar.append(Component.text("▮".repeat(Math.max(0, stacks)), RUIN_FULL))
                .append(Component.text("▯".repeat(Math.max(0, max - stacks)), RUIN_EMPTY));
    }
}
