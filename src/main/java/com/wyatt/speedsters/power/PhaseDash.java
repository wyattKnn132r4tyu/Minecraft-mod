package com.wyatt.speedsters.power;

import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.Vector;

/** Vibrate through solid matter and come out the other side. */
public final class PhaseDash {

    private static final double STEP = 0.25D;

    private final SpeedstersConfig config;

    public PhaseDash(SpeedstersConfig config) {
        this.config = config;
    }

    public boolean attempt(Player player, SpeedsterData data) {
        if (!config.dashEnabled) {
            return false;
        }
        if (data.tier() < config.dashTier) {
            player.sendActionBar(Component.text("Phasing unlocks at tier " + config.dashTier, NamedTextColor.RED));
            return false;
        }
        if (data.isBurnedOut()) {
            player.sendActionBar(Component.text("Speed Force depleted", NamedTextColor.RED));
            return false;
        }

        long now = System.currentTimeMillis();
        if (now < data.dashReadyAtMs()) {
            long remaining = data.dashReadyAtMs() - now;
            player.sendActionBar(Component.text(String.format("Phase dash ready in %.1fs", remaining / 1000.0D),
                    NamedTextColor.GRAY));
            return false;
        }
        if (config.energyEnabled && data.energy() < config.dashEnergyCost) {
            player.sendActionBar(Component.text("Not enough Speed Force", NamedTextColor.RED));
            return false;
        }

        Location start = player.getLocation();
        Location destination = findExit(player, start);
        if (destination == null) {
            player.sendActionBar(Component.text("Nowhere to phase to", NamedTextColor.RED));
            return false;
        }

        World world = start.getWorld();
        drawPath(world, start, destination, data);

        player.teleport(destination, PlayerTeleportEvent.TeleportCause.PLUGIN);
        player.setFallDistance(0.0F);
        if (config.energyEnabled) {
            data.setEnergy(data.energy() - config.dashEnergyCost);
        }
        data.setDashReadyAtMs(now + config.dashCooldownMs);

        world.playSound(start, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.PLAYERS, 0.7F, 1.6F);
        world.playSound(destination, Sound.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.6F, 1.9F);
        world.spawnParticle(Particle.ELECTRIC_SPARK, destination.clone().add(0.0D, 1.0D, 0.0D),
                25, 0.35D, 0.6D, 0.35D, 0.08D);
        return true;
    }

    /** Walks the look vector forward and returns the furthest safe landing spot. */
    private Location findExit(Player player, Location start) {
        World world = start.getWorld();
        Vector direction = start.getDirection();
        if (direction.lengthSquared() == 0.0D) {
            return null;
        }
        direction.normalize();

        Location best = null;
        for (double distance = STEP; distance <= config.dashDistance; distance += STEP) {
            Location probe = start.clone().add(direction.clone().multiply(distance));
            if (!world.getWorldBorder().isInside(probe)) {
                break;
            }
            if (probe.getY() < world.getMinHeight() || probe.getY() > world.getMaxHeight() - 2) {
                break;
            }

            Block feet = probe.getBlock();
            Block head = probe.clone().add(0.0D, 1.0D, 0.0D).getBlock();
            // Blacklisted blocks are hard walls - stop and keep whatever we found so far.
            if (config.dashBlacklist.contains(feet.getType()) || config.dashBlacklist.contains(head.getType())) {
                break;
            }
            if (feet.isPassable() && head.isPassable()) {
                best = probe;
            }
        }

        if (best == null) {
            return null;
        }
        best.setYaw(start.getYaw());
        best.setPitch(start.getPitch());
        return best;
    }

    private void drawPath(World world, Location start, Location destination, SpeedsterData data) {
        Vector delta = destination.toVector().subtract(start.toVector());
        double length = delta.length();
        if (length <= 0.0D) {
            return;
        }
        Vector step = delta.clone().normalize().multiply(0.35D);
        Particle.DustOptions dust = new Particle.DustOptions(data.trailColor().color(), 1.4F);
        Location cursor = start.clone().add(0.0D, 1.0D, 0.0D);
        for (double travelled = 0.0D; travelled < length; travelled += 0.35D) {
            world.spawnParticle(Particle.DUST, cursor, 2, 0.08D, 0.25D, 0.08D, 0.0D, dust);
            cursor.add(step);
        }
    }
}
