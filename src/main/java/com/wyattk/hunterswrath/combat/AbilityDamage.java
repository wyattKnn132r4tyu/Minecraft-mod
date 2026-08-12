package com.wyattk.hunterswrath.combat;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared combat plumbing for the ability shockwaves.
 *
 * <p>Ability damage is routed through {@link #apply} which raises a flag for the
 * duration of the call. The combat listener checks that flag so a shockwave never
 * feeds Ruin stacks or re-triggers Bloodlust on itself.
 */
public final class AbilityDamage {

    private static boolean internal;

    private AbilityDamage() {
    }

    public static boolean isInternal() {
        return internal;
    }

    /** Deals ability damage, bypassing the invulnerability window left by a melee swing. */
    public static void apply(LivingEntity victim, Player source, double amount) {
        if (amount <= 0.0D) {
            return;
        }
        internal = true;
        try {
            victim.setNoDamageTicks(0);
            victim.damage(amount, source);
        } finally {
            internal = false;
        }
    }

    /** Living entities inside the radius that the caster should be able to hit. */
    public static List<LivingEntity> targets(Location center, double radius, Player caster) {
        List<LivingEntity> found = new ArrayList<>();
        if (center.getWorld() == null) {
            return found;
        }
        for (Entity entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStand) {
                continue;
            }
            if (caster != null && entity.getUniqueId().equals(caster.getUniqueId())) {
                continue;
            }
            if (living.isDead() || living.isInvulnerable()) {
                continue;
            }
            if (living instanceof Player player) {
                GameMode mode = player.getGameMode();
                if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                    continue;
                }
            }
            if (living.getLocation().distanceSquared(center) > radius * radius) {
                continue;
            }
            found.add(living);
        }
        return found;
    }

    /**
     * Falloff from the impact point: full strength at the centre, tapering to the
     * minimum at the edge of the radius.
     */
    public static double falloff(Location center, LivingEntity target, double radius, double max, double min) {
        double distance = Math.min(radius, target.getLocation().distance(center));
        double t = radius <= 0.0D ? 0.0D : distance / radius;
        return min + (max - min) * (1.0D - t);
    }

    /** Pushes the target away from the impact point, hardest at the centre. */
    public static void knockback(Location center, LivingEntity target, double radius, double power, double lift) {
        Vector away = target.getLocation().toVector().subtract(center.toVector());
        if (away.lengthSquared() < 1.0E-4D) {
            away = new Vector(Math.random() - 0.5D, 0.0D, Math.random() - 0.5D);
        }
        away.setY(0.0D);
        if (away.lengthSquared() < 1.0E-4D) {
            away = new Vector(1.0D, 0.0D, 0.0D);
        }
        away.normalize();

        double distance = Math.min(radius, target.getLocation().distance(center));
        double scale = radius <= 0.0D ? 1.0D : 1.0D - (distance / radius) * 0.65D;
        away.multiply(power * scale);
        away.setY(lift * scale);
        target.setVelocity(target.getVelocity().multiply(0.25D).add(away));
    }
}
