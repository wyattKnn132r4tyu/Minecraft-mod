package com.wyattk.hunterswrath.ability;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.combat.AbilityDamage;
import com.wyattk.hunterswrath.fx.Flicker;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * Bloodlust - the execution. Five Ruin stacks are spent on the next landed hit,
 * turning it into a downward strike that detonates out of the target.
 */
public final class Bloodlust {

    private final HuntersWrathPlugin plugin;

    public Bloodlust(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Called from the combat listener while the triggering hit is still being
     * processed, so the strike damage is applied by raising the event's damage.
     */
    public void execute(Player player, LivingEntity target, EntityDamageByEntityEvent event) {
        Settings settings = plugin.settings();
        event.setDamage(Math.max(event.getDamage(), settings.bloodlustExecuteDamage));

        Location center = target.getLocation().clone();
        Sfx.execution(center);
        Flicker.impactGlitch(player, settings);
        Flicker.nearby(center, player, settings.flickerRadius,
                Math.min(1.0D, settings.flickerChance * 1.6D), settings.flickerDuration);

        // The shockwave runs a tick later so it never re-enters the damage event
        // that triggered it.
        plugin.getServer().getScheduler().runTask(plugin, () -> shockwave(player, target, center, settings));
        groundWaves(center, settings);
    }

    private void shockwave(Player player, LivingEntity primary, Location center, Settings settings) {
        List<LivingEntity> targets = AbilityDamage.targets(center, settings.bloodlustRadius, player);
        for (LivingEntity target : targets) {
            if (target.getUniqueId().equals(primary.getUniqueId())) {
                // The primary target already took the execution strike itself.
                AbilityDamage.knockback(center, target, settings.bloodlustRadius, settings.bloodlustKnockback * 0.5D, 0.55D);
                continue;
            }
            double damage = AbilityDamage.falloff(center, target, settings.bloodlustRadius,
                    settings.bloodlustMaxDamage, settings.bloodlustMinDamage);
            AbilityDamage.apply(target, player, damage);
            AbilityDamage.knockback(center, target, settings.bloodlustRadius, settings.bloodlustKnockback, 0.6D);
        }
    }

    /**
     * Several waves of black debris crawl outward along the floor, snap back
     * toward the target, and are answered by one enormous warm-white burst.
     */
    private void groundWaves(Location center, Settings settings) {
        int waveGap = 5;
        int waveLength = 10;
        int total = settings.bloodlustWaves * waveGap + waveLength + 14;

        new BukkitRunnable() {
            private int tick;

            @Override
            public void run() {
                if (tick >= total) {
                    cancel();
                    return;
                }

                for (int wave = 0; wave < settings.bloodlustWaves; wave++) {
                    int local = tick - wave * waveGap;
                    if (local < 0 || local >= waveLength) {
                        continue;
                    }
                    double radius = 0.6D + (settings.bloodlustRadius - 0.6D) * (local / (double) waveLength);
                    int points = 22 + local * 3;
                    Fx.ring(center, radius, points, settings.black, 1.7F, new Vector(0.0D, 0.18D, 0.0D));
                    if (local % 3 == 0) {
                        Fx.ring(center.clone().add(0.0D, 0.1D, 0.0D), radius * 0.85D, points / 4,
                                settings.offWhite, 1.0F, null);
                    }
                }

                int collapseStart = settings.bloodlustWaves * waveGap + waveLength;
                if (tick >= collapseStart && tick < collapseStart + 8) {
                    double t = (tick - collapseStart) / 8.0D;
                    double radius = settings.bloodlustRadius * (1.0D - t);
                    Fx.ring(center.clone().add(0.0D, 0.3D * t, 0.0D), Math.max(0.1D, radius), 26,
                            settings.black, 1.8F, null);
                }

                if (tick == collapseStart + 8) {
                    finale(center, settings);
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void finale(Location center, Settings settings) {
        Location core = center.clone().add(0.0D, 1.0D, 0.0D);
        Sfx.deepImpact(core, 1.3F);
        for (int i = 0; i < 90; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.4D, 1.3D));
            Fx.dust(core.clone(), settings.warmWhite, 1.5F, direction);
        }
        for (int i = 0; i < 40; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.2D, 0.8D));
            Fx.dust(core.clone(), settings.black, 2.0F, direction);
        }
        for (int i = 0; i < 5; i++) {
            Fx.square(core, 0.5D + i * 0.45D, settings.black, 1.9F, 6, null);
        }
        Fx.ring(center, 1.8D, 34, settings.offWhite, 1.2F, new Vector(0.0D, 0.25D, 0.0D));
    }
}
