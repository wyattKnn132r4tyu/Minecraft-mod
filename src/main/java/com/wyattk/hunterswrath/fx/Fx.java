package com.wyattk.hunterswrath.fx;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Low level particle helpers. Everything the weapon draws is built out of DUST
 * particles so the whole kit reads as one broken, fragmenting material.
 */
public final class Fx {

    private Fx() {
    }

    private static ThreadLocalRandom rng() {
        return ThreadLocalRandom.current();
    }

    /** A single static dust mote - no velocity, it just flickers and dies. */
    public static void dust(Location loc, Color color, float size) {
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        world.spawnParticle(Particle.DUST, loc, 1, 0.0D, 0.0D, 0.0D, 0.0D,
                new Particle.DustOptions(color, size));
    }

    /** A dust mote with motion. Count 0 makes the offsets act as a velocity vector. */
    public static void dust(Location loc, Color color, float size, Vector velocity) {
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        world.spawnParticle(Particle.DUST, loc, 0, velocity.getX(), velocity.getY(), velocity.getZ(), 1.0D,
                new Particle.DustOptions(color, size));
    }

    /** Dust that fades from one colour into another mid-flight. */
    public static void transition(Location loc, Color from, Color to, float size) {
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        world.spawnParticle(Particle.DUST_COLOR_TRANSITION, loc, 1, 0.0D, 0.0D, 0.0D, 0.0D,
                new Particle.DustTransition(from, to, size));
    }

    /**
     * The signature shape of the weapon: a hard edged square outline at a random
     * orientation, drawn all at once so it snaps into view and flickers out
     * rather than sweeping smoothly through the air.
     */
    public static void square(Location center, double half, Color color, float size, int perSide, Vector drift) {
        Vector normal = randomUnit();
        Vector u = orthogonal(normal).normalize();
        Vector v = normal.getCrossProduct(u).normalize();

        for (int i = 0; i < perSide; i++) {
            double t = perSide == 1 ? 0.0D : -1.0D + 2.0D * i / (perSide - 1);
            double a = t * half;
            edge(center, u, v, a, -half, color, size, drift);
            edge(center, u, v, a, half, color, size, drift);
            edge(center, u, v, -half, a, color, size, drift);
            edge(center, u, v, half, a, color, size, drift);
        }
    }

    private static void edge(Location center, Vector u, Vector v, double a, double b,
                             Color color, float size, Vector drift) {
        Location point = center.clone().add(
                u.getX() * a + v.getX() * b,
                u.getY() * a + v.getY() * b,
                u.getZ() * a + v.getZ() * b);
        if (drift == null) {
            dust(point, color, size);
        } else {
            dust(point, color, size, drift);
        }
    }

    /** Horizontal ring of dust, used for shockwave fronts. */
    public static void ring(Location center, double radius, int points, Color color, float size, Vector drift) {
        double step = (Math.PI * 2.0D) / Math.max(1, points);
        for (int i = 0; i < points; i++) {
            double angle = step * i;
            Location point = center.clone().add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            if (drift == null) {
                dust(point, color, size);
            } else {
                dust(point, color, size, drift);
            }
        }
    }

    /**
     * Ragged arc in front of a direction - the ground tearing open rather than a
     * clean geometric sweep.
     */
    public static void jaggedArc(Location origin, Vector forward, double radius, double spreadRadians,
                                 int points, Color color, float size, Vector drift) {
        double baseYaw = Math.atan2(forward.getZ(), forward.getX());
        for (int i = 0; i < points; i++) {
            double t = points == 1 ? 0.5D : (double) i / (points - 1);
            double angle = baseYaw - spreadRadians / 2.0D + spreadRadians * t;
            double jitter = radius * (0.72D + rng().nextDouble() * 0.42D);
            Location point = origin.clone().add(
                    Math.cos(angle) * jitter,
                    rng().nextDouble() * 0.35D,
                    Math.sin(angle) * jitter);
            if (drift == null) {
                dust(point, color, size);
            } else {
                dust(point, color, size, drift);
            }
        }
    }

    /** Straight line of dust between two points. */
    public static void line(Location from, Location to, int points, Color color, float size, Vector drift) {
        Vector delta = to.toVector().subtract(from.toVector());
        for (int i = 0; i < points; i++) {
            double t = points == 1 ? 0.0D : (double) i / (points - 1);
            Location point = from.clone().add(delta.getX() * t, delta.getY() * t, delta.getZ() * t);
            if (drift == null) {
                dust(point, color, size);
            } else {
                dust(point, color, size, drift);
            }
        }
    }

    /** Random unit vector on the sphere. */
    public static Vector randomUnit() {
        double z = rng().nextDouble() * 2.0D - 1.0D;
        double a = rng().nextDouble() * Math.PI * 2.0D;
        double r = Math.sqrt(1.0D - z * z);
        return new Vector(Math.cos(a) * r, z, Math.sin(a) * r);
    }

    /** Any vector perpendicular to the given one. */
    public static Vector orthogonal(Vector v) {
        Vector candidate = Math.abs(v.getY()) < 0.9D ? new Vector(0.0D, 1.0D, 0.0D) : new Vector(1.0D, 0.0D, 0.0D);
        return v.getCrossProduct(candidate);
    }

    public static double random(double min, double max) {
        return min + rng().nextDouble() * (max - min);
    }

    public static boolean chance(double probability) {
        return rng().nextDouble() < probability;
    }

    public static int randomInt(int boundInclusiveMin, int boundInclusiveMax) {
        if (boundInclusiveMax <= boundInclusiveMin) {
            return boundInclusiveMin;
        }
        return rng().nextInt(boundInclusiveMin, boundInclusiveMax + 1);
    }
}
