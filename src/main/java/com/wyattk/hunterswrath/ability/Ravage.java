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
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * Ravage - the axe is hauled overhead for a beat, then driven into the ground.
 * The impact throws everything nearby outwards, hardest at the point of impact,
 * and the ring of debris snaps back into the weapon afterwards.
 */
public final class Ravage {

    private final HuntersWrathPlugin plugin;

    public Ravage(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    public void cast(Player player) {
        Settings settings = plugin.settings();
        plugin.cooldowns().set(player.getUniqueId(), Ability.RAVAGE, settings.ravageCooldown);
        Flicker.impactGlitch(player, settings);
        Sfx.windup(player.getEyeLocation());

        new BukkitRunnable() {
            private int tick;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    cancel();
                    return;
                }
                if (tick >= settings.ravageWindup) {
                    cancel();
                    slam(player);
                    return;
                }
                windupFrame(player, tick / (double) settings.ravageWindup);
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** Debris dragged upward around the wielder while the axe is raised. */
    private void windupFrame(Player player, double progress) {
        Settings settings = plugin.settings();
        Location base = player.getLocation();
        int count = 4 + (int) (progress * 6.0D);
        for (int i = 0; i < count; i++) {
            Location point = base.clone().add(
                    Fx.random(-0.9D, 0.9D),
                    Fx.random(0.0D, 1.4D),
                    Fx.random(-0.9D, 0.9D));
            Vector lift = new Vector(0.0D, Fx.random(0.18D, 0.45D), 0.0D);
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(point, dark ? settings.black : settings.offWhite, dark ? 1.3F : 0.9F, lift);
        }
        Fx.square(player.getEyeLocation().add(0.0D, 0.45D + progress * 0.35D, 0.0D),
                0.35D + progress * 0.3D, settings.black, 1.2F, 4, null);
    }

    private void slam(Player player) {
        Settings settings = plugin.settings();
        Vector forward = player.getLocation().getDirection().setY(0.0D);
        if (forward.lengthSquared() < 1.0E-4D) {
            forward = new Vector(0.0D, 0.0D, 1.0D);
        }
        forward.normalize();

        Location impact = player.getLocation().add(forward.clone().multiply(settings.ravageReach));
        impact.setY(player.getLocation().getY());

        Sfx.deepImpact(impact, 1.0F);
        Flicker.nearby(impact, player, settings.flickerRadius, settings.flickerChance, settings.flickerDuration);

        List<LivingEntity> targets = AbilityDamage.targets(impact, settings.ravageRadius, player);
        for (LivingEntity target : targets) {
            double damage = AbilityDamage.falloff(impact, target, settings.ravageRadius,
                    settings.ravageMaxDamage, settings.ravageMinDamage);
            AbilityDamage.apply(target, player, damage);
            AbilityDamage.knockback(impact, target, settings.ravageRadius, settings.ravageKnockback, 0.45D);
        }

        eruption(impact, forward, settings);
        ringPulse(player, impact, settings);
    }

    /** Black debris tearing out of the ground in a ragged arc, white shards cutting through it. */
    private void eruption(Location impact, Vector forward, Settings settings) {
        for (int pass = 0; pass < 3; pass++) {
            double radius = 1.2D + pass * 1.3D;
            Fx.jaggedArc(impact, forward, radius, Math.toRadians(150.0D), 16 + pass * 6,
                    settings.black, 1.7F, new Vector(0.0D, Fx.random(0.2D, 0.55D), 0.0D));
        }
        for (int i = 0; i < 26; i++) {
            Vector shard = forward.clone()
                    .rotateAroundY(Fx.random(-1.3D, 1.3D))
                    .multiply(Fx.random(0.35D, 0.9D))
                    .setY(Fx.random(0.25D, 0.8D));
            Fx.dust(impact.clone().add(Fx.random(-0.6D, 0.6D), 0.1D, Fx.random(-0.6D, 0.6D)),
                    settings.warmWhite, 1.2F, shard);
        }
        for (int i = 0; i < 3; i++) {
            Fx.square(impact.clone().add(0.0D, 0.6D + i * 0.4D, 0.0D), 0.5D + i * 0.35D,
                    settings.black, 1.6F, 5, null);
        }
    }

    /** Ring of black and white debris that expands, stalls, then rips back into the axe. */
    private void ringPulse(Player player, Location impact, Settings settings) {
        new BukkitRunnable() {
            private int tick;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }
                int expandTicks = 12;
                int collapseTicks = 8;
                if (tick < expandTicks) {
                    double radius = 0.6D + (settings.ravageRadius - 0.6D) * (tick / (double) expandTicks);
                    int points = 18 + tick * 2;
                    Fx.ring(impact, radius, points, settings.black, 1.5F, null);
                    Fx.ring(impact.clone().add(0.0D, 0.15D, 0.0D), radius * 0.94D, points / 3,
                            settings.offWhite, 1.0F, null);
                } else if (tick < expandTicks + collapseTicks) {
                    double t = (tick - expandTicks) / (double) collapseTicks;
                    Location hand = player.getEyeLocation().subtract(0.0D, 0.35D, 0.0D);
                    double radius = settings.ravageRadius * (1.0D - t);
                    for (int i = 0; i < 20; i++) {
                        double angle = (Math.PI * 2.0D / 20.0D) * i;
                        Location edge = impact.clone().add(Math.cos(angle) * radius, 0.15D, Math.sin(angle) * radius);
                        Location toward = edge.clone().add(
                                (hand.getX() - edge.getX()) * t,
                                (hand.getY() - edge.getY()) * t,
                                (hand.getZ() - edge.getZ()) * t);
                        boolean dark = Fx.chance(0.8D);
                        Fx.dust(toward, dark ? settings.black : settings.warmWhite, dark ? 1.4F : 1.0F);
                    }
                } else {
                    Flicker.selfFragments(player, settings);
                    cancel();
                    return;
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
