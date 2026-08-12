package com.wyattk.hunterswrath.fx;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;

/**
 * Layered, heavily pitched-down sound stacks. Nothing here is a single vanilla
 * sound - the "distorted" feel comes from stacking a boom, an anvil and a wither
 * groan at low pitch.
 */
public final class Sfx {

    private Sfx() {
    }

    private static void play(Location loc, Sound sound, float volume, float pitch) {
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        world.playSound(loc, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    /** The deep, distorted slam shared by Ravage, Deadly Pursuit and Bloodlust. */
    public static void deepImpact(Location loc, float scale) {
        play(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.1F * scale, 0.42F);
        play(loc, Sound.BLOCK_ANVIL_LAND, 0.7F * scale, 0.45F);
        play(loc, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.8F * scale, 0.6F);
        play(loc, Sound.ENTITY_WITHER_HURT, 0.6F * scale, 0.5F);
    }

    /** Short scrape as the axe is hauled up before a slam. */
    public static void windup(Location loc) {
        play(loc, Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 0.8F, 0.6F);
        play(loc, Sound.BLOCK_DEEPSLATE_BREAK, 0.6F, 0.5F);
    }

    /** The mark latching onto a target. */
    public static void markApplied(Location loc) {
        play(loc, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 0.8F, 0.7F);
        play(loc, Sound.ENTITY_WARDEN_HEARTBEAT, 0.9F, 0.5F);
    }

    /** Stored weight caving in on itself. */
    public static void collapse(Location loc, float scale) {
        play(loc, Sound.BLOCK_SCULK_CATALYST_BLOOM, 0.9F * scale, 0.5F);
        play(loc, Sound.ENTITY_GENERIC_EXPLODE, 0.6F * scale, 0.5F);
        play(loc, Sound.ENTITY_WITHER_BREAK_BLOCK, 0.5F * scale, 0.4F);
    }

    /** Ruin reaching five stacks. */
    public static void charged(Location loc) {
        play(loc, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.9F, 0.5F);
        play(loc, Sound.ENTITY_WARDEN_ANGRY, 0.5F, 0.6F);
    }

    /** Ruin ticking up. Pitch climbs with the stack count. */
    public static void stack(Location loc, int stacks, int max) {
        float pitch = 0.55F + (0.5F * stacks / Math.max(1, max));
        play(loc, Sound.BLOCK_NOTE_BLOCK_BASS, 0.7F, pitch);
        play(loc, Sound.ENTITY_WARDEN_TENDRIL_CLICKS, 0.4F, pitch);
    }

    /** The execution strike. */
    public static void execution(Location loc) {
        play(loc, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.4F, 0.45F);
        play(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.4F, 0.35F);
        play(loc, Sound.ENTITY_RAVAGER_ROAR, 1.0F, 0.4F);
        play(loc, Sound.ITEM_TRIDENT_THUNDER, 0.9F, 0.5F);
        play(loc, Sound.BLOCK_ANVIL_LAND, 0.8F, 0.4F);
    }

    /** The leap at the start of Deadly Pursuit. */
    public static void leap(Location loc) {
        play(loc, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.9F, 0.5F);
        play(loc, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 0.7F, 0.5F);
    }

    /** Failed activation. */
    public static void denied(Location loc) {
        play(loc, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6F, 0.5F);
    }
}
