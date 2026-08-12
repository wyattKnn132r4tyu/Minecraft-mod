package com.wyattk.hunterswrath.ability;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.fx.Flicker;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.state.Ability;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Fear of the Hunt - sneak and right click a target to hang a mark of stored
 * weight over their head. {@link com.wyattk.hunterswrath.state.MarkManager} owns
 * the mark once it lands; this class only handles acquiring the target.
 */
public final class FearOfTheHunt {

    private final HuntersWrathPlugin plugin;

    public FearOfTheHunt(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    /** Casts at whatever the player is looking at. Returns false when nothing was in range. */
    public boolean cast(Player player) {
        LivingEntity target = findTarget(player);
        if (target == null) {
            return false;
        }
        return cast(player, target);
    }

    public boolean cast(Player player, LivingEntity target) {
        if (target == null || target.isDead() || target.getUniqueId().equals(player.getUniqueId())) {
            return false;
        }
        if (target instanceof Player victim && victim.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }

        Settings settings = plugin.settings();
        plugin.cooldowns().set(player.getUniqueId(), Ability.FEAR_OF_THE_HUNT, settings.fearCooldown);
        plugin.marks().apply(player, target);

        Flicker.impactGlitch(player, settings);
        Flicker.nearby(target.getLocation(), player, settings.flickerRadius,
                settings.flickerChance, settings.flickerDuration);

        tether(player, target, settings);
        return true;
    }

    /** A short-lived line of black fragments linking the hunter to the marked target. */
    private void tether(Player player, LivingEntity target, Settings settings) {
        Location from = player.getEyeLocation().subtract(0.0D, 0.25D, 0.0D);
        Location to = target.getLocation().add(0.0D, target.getHeight() + 0.5D, 0.0D);
        if (from.getWorld() == null || !from.getWorld().equals(to.getWorld())) {
            return;
        }
        int points = (int) Math.max(6.0D, Math.min(40.0D, from.distance(to) * 3.0D));
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            Location point = from.clone().add(
                    (to.getX() - from.getX()) * t + Fx.random(-0.12D, 0.12D),
                    (to.getY() - from.getY()) * t + Fx.random(-0.12D, 0.12D),
                    (to.getZ() - from.getZ()) * t + Fx.random(-0.12D, 0.12D));
            boolean dark = Fx.chance(0.87D);
            Fx.dust(point, dark ? settings.black : settings.offWhite, dark ? 1.2F : 0.8F,
                    new Vector(0.0D, -0.04D, 0.0D));
        }
    }

    private LivingEntity findTarget(Player player) {
        double range = plugin.settings().fearRange;
        RayTraceResult result = player.getWorld().rayTraceEntities(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                range,
                0.6D,
                entity -> isValidTarget(player, entity));
        if (result == null || result.getHitEntity() == null) {
            return null;
        }
        return (LivingEntity) result.getHitEntity();
    }

    private boolean isValidTarget(Player player, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof ArmorStand) {
            return false;
        }
        if (entity.getUniqueId().equals(player.getUniqueId()) || entity.isDead()) {
            return false;
        }
        if (entity instanceof Player victim) {
            GameMode mode = victim.getGameMode();
            return mode != GameMode.SPECTATOR && mode != GameMode.CREATIVE;
        }
        return true;
    }
}
