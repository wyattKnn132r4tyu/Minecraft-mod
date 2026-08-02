package com.wyatt.speedsters.power;

import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Run across water instead of sinking into it. Sneak to drop in deliberately. */
public final class WaterRun {

    private final SpeedstersConfig config;

    public WaterRun(SpeedstersConfig config) {
        this.config = config;
    }

    public boolean tick(Player player, SpeedsterData data) {
        if (!config.waterRunEnabled
                || data.tier() < config.waterRunTier
                || data.charge() < config.waterRunMinCharge
                || player.isSneaking()) {
            return false;
        }

        Location loc = player.getLocation();
        Material feet = loc.getBlock().getType();
        Material below = loc.clone().subtract(0.0D, 0.2D, 0.0D).getBlock().getType();
        boolean overWater = feet == Material.WATER || below == Material.WATER;
        if (!overWater) {
            return false;
        }

        Vector velocity = player.getVelocity();
        if (feet == Material.WATER) {
            // Submerged: climb back to the surface.
            velocity.setY(0.22D);
        } else if (velocity.getY() < 0.0D) {
            velocity.setY(0.0D);
        }

        // Water drag would otherwise kill all momentum, so top the player up.
        double horizontal = Math.hypot(velocity.getX(), velocity.getZ());
        if (horizontal < 0.32D) {
            Vector look = loc.getDirection().setY(0.0D);
            if (look.lengthSquared() > 0.0D) {
                look.normalize().multiply(0.3D * data.charge());
                velocity.setX(look.getX());
                velocity.setZ(look.getZ());
            }
        }

        player.setVelocity(velocity);
        player.setFallDistance(0.0F);

        player.getWorld().spawnParticle(Particle.SPLASH, loc.getX(), loc.getY() + 0.1D, loc.getZ(),
                6, 0.25D, 0.05D, 0.25D, 0.03D);
        return true;
    }
}
