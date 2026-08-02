package com.wyatt.speedsters.power;

import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Vertical and ceiling movement: run up walls, then run along the roof. */
public final class WallRun {

    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    private final SpeedstersConfig config;

    public WallRun(SpeedstersConfig config) {
        this.config = config;
    }

    /** Runs wall/ceiling movement and returns the extra energy drain to apply. */
    public double tick(Player player, SpeedsterData data) {
        if (isGrounded(player)) {
            data.setWallTicks(0);
            return 0.0D;
        }

        if (ceilingRun(player, data)) {
            return config.ceilingRunDrain;
        }

        if (!config.wallRunEnabled
                || data.tier() < config.wallRunTier
                || data.charge() < config.wallRunMinCharge) {
            data.setWallTicks(0);
            return 0.0D;
        }

        BlockFace wall = findWall(player);
        if (wall == null) {
            data.setWallTicks(0);
            return 0.0D;
        }

        if (data.wallTicks() >= config.wallRunMaxTicks) {
            // Out of grip - fall away from the wall.
            return 0.0D;
        }
        data.setWallTicks(data.wallTicks() + 1);

        // Climb power fades the longer you hang on, so wall runs stay punchy.
        double fade = 1.0D - (data.wallTicks() / (double) config.wallRunMaxTicks) * 0.5D;
        double climb = config.wallRunClimbSpeed * data.charge() * fade;

        Vector velocity = player.getVelocity();
        velocity.setY(Math.max(velocity.getY(), climb));
        velocity.add(new Vector(wall.getModX(), 0, wall.getModZ()).multiply(0.08D));
        player.setVelocity(velocity);
        player.setFallDistance(0.0F);

        Location contact = player.getLocation().add(wall.getModX() * 0.4D, 1.0D, wall.getModZ() * 0.4D);
        player.getWorld().spawnParticle(Particle.CRIT, contact, 3, 0.1D, 0.2D, 0.1D, 0.02D);
        return config.wallRunDrain;
    }

    private boolean ceilingRun(Player player, SpeedsterData data) {
        if (!config.ceilingRunEnabled
                || data.tier() < config.ceilingRunTier
                || data.charge() < config.ceilingRunMinCharge) {
            return false;
        }

        Block above = player.getLocation().add(0.0D, 2.3D, 0.0D).getBlock();
        if (!above.getType().isSolid()) {
            return false;
        }

        Vector velocity = player.getVelocity();
        velocity.setY(0.06D);
        Vector look = player.getLocation().getDirection().setY(0.0D);
        if (look.lengthSquared() > 0.0D) {
            look.normalize().multiply(0.36D * data.charge());
            velocity.setX(look.getX());
            velocity.setZ(look.getZ());
        }
        player.setVelocity(velocity);
        player.setFallDistance(0.0F);

        Location head = player.getLocation().add(0.0D, 2.0D, 0.0D);
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, head, 4, 0.2D, 0.1D, 0.2D, 0.02D);
        return true;
    }

    /** Player#isOnGround is client-reported, so check the block underfoot instead. */
    private boolean isGrounded(Player player) {
        Block below = player.getLocation().subtract(0.0D, 0.1D, 0.0D).getBlock();
        return !below.isPassable();
    }

    /** Finds a solid face the player is actually moving into. */
    private BlockFace findWall(Player player) {
        Location loc = player.getLocation();
        Vector facing = loc.getDirection().setY(0.0D);
        if (facing.lengthSquared() == 0.0D) {
            return null;
        }
        facing.normalize();

        for (BlockFace side : SIDES) {
            Vector normal = new Vector(side.getModX(), 0, side.getModZ());
            if (facing.dot(normal) < 0.35D) {
                continue;
            }
            Block feet = loc.getBlock().getRelative(side);
            Block chest = loc.clone().add(0.0D, 1.0D, 0.0D).getBlock().getRelative(side);
            if (feet.getType().isSolid() || chest.getType().isSolid()) {
                return side;
            }
        }
        return null;
    }
}
