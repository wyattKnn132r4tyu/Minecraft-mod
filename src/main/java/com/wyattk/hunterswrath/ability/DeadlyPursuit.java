package com.wyattk.hunterswrath.ability;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.combat.AbilityDamage;
import com.wyattk.hunterswrath.fx.Flicker;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import com.wyattk.hunterswrath.state.Ability;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Deadly Pursuit - a short lunge in the direction the hunter is facing that ends
 * in a ground slam. The caster is immune to their own shockwave; everyone else
 * inside it eats damage, knockback, Slowness and Weakness, and the impact point
 * keeps a cracked scar on the floor for a few seconds.
 */
public final class DeadlyPursuit {

    private final HuntersWrathPlugin plugin;

    public DeadlyPursuit(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    public void cast(Player player) {
        Settings settings = plugin.settings();
        plugin.cooldowns().set(player.getUniqueId(), Ability.DEADLY_PURSUIT, settings.pursuitCooldown);

        Vector direction = player.getLocation().getDirection();
        direction.setY(Math.max(-0.2D, Math.min(0.35D, direction.getY())));
        if (direction.lengthSquared() < 1.0E-4D) {
            direction = new Vector(0.0D, 0.0D, 1.0D);
        }
        direction.normalize().multiply(settings.pursuitForward);
        direction.setY(settings.pursuitUpward);
        player.setVelocity(direction);

        Sfx.leap(player.getLocation());
        Flicker.impactGlitch(player, settings);
        launchTrail(player, settings);

        new BukkitRunnable() {
            private int tick;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    cancel();
                    return;
                }
                trailFrame(player, settings);
                boolean grounded = tick > 3 && (player.isOnGround() || !isAirBelow(player));
                if (grounded || tick >= settings.pursuitMaxAirTicks) {
                    cancel();
                    slam(player, settings);
                    return;
                }
                tick++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private boolean isAirBelow(Player player) {
        Location below = player.getLocation().subtract(0.0D, 0.15D, 0.0D);
        return below.getBlock().isPassable();
    }

    private void launchTrail(Player player, Settings settings) {
        Location base = player.getLocation();
        for (int i = 0; i < 22; i++) {
            Vector kick = Fx.randomUnit().multiply(Fx.random(0.15D, 0.5D)).setY(Fx.random(-0.4D, -0.05D));
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(base.clone().add(Fx.random(-0.5D, 0.5D), Fx.random(0.0D, 0.5D), Fx.random(-0.5D, 0.5D)),
                    dark ? settings.black : settings.warmWhite, dark ? 1.4F : 1.0F, kick);
        }
        Fx.square(base.clone().add(0.0D, 0.2D, 0.0D), 0.8D, settings.black, 1.5F, 5, null);
    }

    private void trailFrame(Player player, Settings settings) {
        Location base = player.getLocation().add(0.0D, 0.9D, 0.0D);
        for (int i = 0; i < 4; i++) {
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(base.clone().add(Fx.random(-0.35D, 0.35D), Fx.random(-0.6D, 0.4D), Fx.random(-0.35D, 0.35D)),
                    dark ? settings.black : settings.offWhite, dark ? 1.2F : 0.8F);
        }
        if (Fx.chance(0.5D)) {
            Fx.square(base, 0.5D, settings.black, 1.1F, 3, new Vector(0.0D, -0.05D, 0.0D));
        }
    }

    private void slam(Player player, Settings settings) {
        Location impact = player.getLocation();
        Sfx.deepImpact(impact, 1.1F);
        Flicker.nearby(impact, player, settings.flickerRadius, settings.flickerChance, settings.flickerDuration);

        List<LivingEntity> targets = AbilityDamage.targets(impact, settings.pursuitRadius, player);
        for (LivingEntity target : targets) {
            double damage = AbilityDamage.falloff(impact, target, settings.pursuitRadius,
                    settings.pursuitMaxDamage, settings.pursuitMinDamage);
            AbilityDamage.apply(target, player, damage);
            AbilityDamage.knockback(impact, target, settings.pursuitRadius, settings.pursuitKnockback, 0.5D);
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                    settings.pursuitSlownessTicks, 1, false, true, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS,
                    settings.pursuitWeaknessTicks, 0, false, true, true));
        }

        shockwave(impact, settings);
        cracks(impact, settings);
    }

    /** Vertical black columns off the floor plus warm-white shards skidding outward. */
    private void shockwave(Location impact, Settings settings) {
        new BukkitRunnable() {
            private int tick;

            @Override
            public void run() {
                int frames = 10;
                if (tick >= frames) {
                    cancel();
                    return;
                }
                double radius = 0.7D + (settings.pursuitRadius - 0.7D) * (tick / (double) frames);
                int points = 20 + tick * 4;
                Fx.ring(impact, radius, points, settings.black, 1.5F, new Vector(0.0D, 0.45D, 0.0D));

                for (int i = 0; i < 10; i++) {
                    double angle = Fx.random(0.0D, Math.PI * 2.0D);
                    Location point = impact.clone().add(Math.cos(angle) * radius, 0.05D, Math.sin(angle) * radius);
                    Vector skid = new Vector(Math.cos(angle), 0.03D, Math.sin(angle)).multiply(0.7D);
                    Fx.dust(point, settings.warmWhite, 1.1F, skid);
                }
                if (tick % 2 == 0) {
                    Fx.square(impact.clone().add(0.0D, 0.8D + tick * 0.12D, 0.0D), 0.6D + tick * 0.12D,
                            settings.black, 1.6F, 5, null);
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** A jagged scar of black dust left on the floor at the point of impact. */
    private void cracks(Location impact, Settings settings) {
        List<Location> points = new ArrayList<>();
        int arms = 7;
        for (int arm = 0; arm < arms; arm++) {
            double angle = (Math.PI * 2.0D / arms) * arm + Fx.random(-0.2D, 0.2D);
            double radius = 0.0D;
            Location cursor = impact.clone().add(0.0D, 0.06D, 0.0D);
            while (radius < settings.pursuitRadius * 0.75D) {
                double step = Fx.random(0.25D, 0.5D);
                radius += step;
                angle += Fx.random(-0.35D, 0.35D);
                cursor = impact.clone().add(Math.cos(angle) * radius, 0.06D, Math.sin(angle) * radius);
                points.add(cursor.clone());
            }
        }

        new BukkitRunnable() {
            private int elapsed;

            @Override
            public void run() {
                if (elapsed >= settings.pursuitCrackTicks) {
                    cancel();
                    return;
                }
                float fade = 1.0F - (float) elapsed / settings.pursuitCrackTicks;
                for (Location point : points) {
                    if (!Fx.chance(0.55D)) {
                        continue;
                    }
                    boolean dark = Fx.chance(0.85D);
                    Fx.dust(point, dark ? settings.black : settings.warmWhite,
                            Math.max(0.4F, (dark ? 1.2F : 0.8F) * fade));
                }
                elapsed += 4;
            }
        }.runTaskTimer(plugin, 4L, 4L);
    }
}
