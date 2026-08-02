package com.wyatt.speedsters.power;

import com.wyatt.speedsters.data.SpeedsterData;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Deque;

/** Lightning trail and afterimages left behind a moving speedster. */
public final class TrailRenderer {

    private static final double MIN_CHARGE = 0.15D;

    public void tick(Player player, SpeedsterData data) {
        Deque<Location> afterimages = data.afterimages();
        double charge = data.charge();
        if (charge < MIN_CHARGE) {
            afterimages.clear();
            return;
        }

        afterimages.addFirst(player.getLocation());
        int max = 2 + (int) (charge * 10.0D);
        while (afterimages.size() > max) {
            afterimages.removeLast();
        }

        World world = player.getWorld();
        Particle.DustOptions dust = new Particle.DustOptions(data.trailColor().color(), 1.0F + (float) charge);

        int index = 0;
        for (Location image : afterimages) {
            // Skip the newest sample so the trail sits behind the player, not on them.
            if (index++ == 0) {
                continue;
            }
            double height = 0.3D + (index % 4) * 0.45D;
            world.spawnParticle(Particle.DUST, image.getX(), image.getY() + height, image.getZ(),
                    2, 0.12D, 0.25D, 0.12D, 0.0D, dust);
        }

        Location feet = player.getLocation();
        if (charge > 0.65D) {
            world.spawnParticle(Particle.ELECTRIC_SPARK, feet.getX(), feet.getY() + 0.2D, feet.getZ(),
                    3, 0.25D, 0.1D, 0.25D, 0.02D);
        }
        if (charge >= 0.99D) {
            world.spawnParticle(Particle.CLOUD, feet.getX(), feet.getY() + 0.1D, feet.getZ(),
                    2, 0.2D, 0.05D, 0.2D, 0.01D);
        }
    }
}
