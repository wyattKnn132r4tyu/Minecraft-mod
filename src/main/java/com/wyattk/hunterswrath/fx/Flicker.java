package com.wyattk.hunterswrath.fx;

import com.wyattk.hunterswrath.Settings;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * The Darkness "pressure" flickers, plus the impact glitch that fires over the
 * wielder's own model whenever an ability goes off.
 */
public final class Flicker {

    private Flicker() {
    }

    /** Rolls the chance for every nearby player and briefly blacks out the unlucky ones. */
    public static void nearby(Location center, Player caster, double radius, double chance, int durationTicks) {
        if (center.getWorld() == null || chance <= 0.0D) {
            return;
        }
        for (Entity entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof Player player)) {
                continue;
            }
            if (caster != null && player.getUniqueId().equals(caster.getUniqueId())) {
                continue;
            }
            if (player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            if (!Fx.chance(chance)) {
                continue;
            }
            darkness(player, durationTicks);
        }
    }

    public static void darkness(Player player, int durationTicks) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, durationTicks, 0, false, false, false));
    }

    public static void blindness(Player player, int durationTicks) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, durationTicks, 0, false, false, false));
    }

    /**
     * Two ticks of black-and-white fragments right on top of the caster paired
     * with a hard screen flicker - the "impact glitch" that sells every cast.
     */
    public static void impactGlitch(Player player, Settings settings) {
        if (!settings.selfFlickerEnabled) {
            return;
        }
        if (settings.selfFlickerBlindness) {
            blindness(player, settings.selfFlickerDuration);
        } else {
            darkness(player, settings.selfFlickerDuration);
        }
        selfFragments(player, settings);
    }

    /** The burst of fragments drawn directly over the player model. */
    public static void selfFragments(Player player, Settings settings) {
        Location body = player.getLocation().add(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < 14; i++) {
            Location point = body.clone().add(
                    Fx.random(-0.55D, 0.55D),
                    Fx.random(-0.9D, 0.85D),
                    Fx.random(-0.55D, 0.55D));
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(point, dark ? settings.black : settings.warmWhite, dark ? 1.5F : 1.1F);
        }
        Fx.square(body, 0.75D, settings.black, 1.4F, 4, new Vector(0.0D, -0.02D, 0.0D));
        Fx.square(body, 0.55D, settings.offWhite, 1.0F, 3, null);
    }
}
