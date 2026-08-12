package com.wyattk.hunterswrath;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Typed snapshot of config.yml. Re-created on every reload so the rest of the
 * plugin can hold plain final fields instead of hitting the config on every tick.
 */
public final class Settings {

    public final Material itemMaterial;
    public final double itemAttackDamage;
    public final double itemAttackSpeed;
    public final boolean itemUnbreakable;

    public final Color black;
    public final Color offWhite;
    public final Color warmWhite;

    public final int auraPeriod;
    public final int auraSquaresPerTick;
    public final double auraBlackChance;
    public final float auraBaseSize;
    public final double auraFallChance;

    public final int auraDarknessPeriod;
    public final double auraDarknessRadius;
    public final double auraDarknessChance;
    public final int auraDarknessDuration;

    public final int ruinMaxStacks;
    public final int ruinDecayTicks;
    public final boolean ruinResetOnMiss;
    public final boolean ruinActionBar;

    public final int ravageCooldown;
    public final int ravageWindup;
    public final double ravageReach;
    public final double ravageRadius;
    public final double ravageMaxDamage;
    public final double ravageMinDamage;
    public final double ravageKnockback;

    public final int fearCooldown;
    public final double fearRange;
    public final int fearDurationTicks;
    public final int fearSlownessAmplifier;
    public final double fearJumpReduction;
    public final double fearBonusDamage;
    public final double fearLayerBonus;
    public final double fearCollapseKnockback;
    public final int fearCollapseSlownessTicks;
    public final int fearCollapseSlownessAmplifier;

    public final int pursuitCooldown;
    public final double pursuitForward;
    public final double pursuitUpward;
    public final int pursuitMaxAirTicks;
    public final double pursuitRadius;
    public final double pursuitMaxDamage;
    public final double pursuitMinDamage;
    public final double pursuitKnockback;
    public final int pursuitSlownessTicks;
    public final int pursuitWeaknessTicks;
    public final int pursuitCrackTicks;

    public final double bloodlustExecuteDamage;
    public final double bloodlustRadius;
    public final double bloodlustMaxDamage;
    public final double bloodlustMinDamage;
    public final double bloodlustKnockback;
    public final int bloodlustWaves;

    public final double flickerChance;
    public final double flickerRadius;
    public final int flickerDuration;

    public final boolean selfFlickerEnabled;
    public final int selfFlickerDuration;
    public final boolean selfFlickerBlindness;

    public Settings(FileConfiguration cfg) {
        Material mat = Material.matchMaterial(cfg.getString("item.material", "NETHERITE_AXE"));
        this.itemMaterial = mat == null ? Material.NETHERITE_AXE : mat;
        this.itemAttackDamage = cfg.getDouble("item.attack-damage", 9.0D);
        this.itemAttackSpeed = cfg.getDouble("item.attack-speed", 1.0D);
        this.itemUnbreakable = cfg.getBoolean("item.unbreakable", true);

        this.black = color(cfg, "colors.black", 0, 0, 0);
        this.offWhite = color(cfg, "colors.off-white", 220, 220, 215);
        this.warmWhite = color(cfg, "colors.warm-white", 255, 240, 214);

        this.auraPeriod = Math.max(1, cfg.getInt("aura.period-ticks", 2));
        this.auraSquaresPerTick = Math.max(1, cfg.getInt("aura.squares-per-tick", 2));
        this.auraBlackChance = cfg.getDouble("aura.black-chance", 0.86D);
        this.auraBaseSize = (float) cfg.getDouble("aura.base-size", 0.7D);
        this.auraFallChance = cfg.getDouble("aura.fall-chance", 0.3D);

        this.auraDarknessPeriod = Math.max(20, cfg.getInt("aura.darkness.period-ticks", 60));
        this.auraDarknessRadius = cfg.getDouble("aura.darkness.radius", 8.0D);
        this.auraDarknessChance = cfg.getDouble("aura.darkness.chance", 0.12D);
        this.auraDarknessDuration = cfg.getInt("aura.darkness.duration-ticks", 25);

        this.ruinMaxStacks = Math.max(1, cfg.getInt("ruin.max-stacks", 5));
        this.ruinDecayTicks = Math.max(20, cfg.getInt("ruin.decay-ticks", 120));
        this.ruinResetOnMiss = cfg.getBoolean("ruin.reset-on-miss", true);
        this.ruinActionBar = cfg.getBoolean("ruin.action-bar", true);

        this.ravageCooldown = cfg.getInt("abilities.ravage.cooldown-seconds", 12);
        this.ravageWindup = Math.max(1, cfg.getInt("abilities.ravage.windup-ticks", 8));
        this.ravageReach = cfg.getDouble("abilities.ravage.reach", 3.0D);
        this.ravageRadius = cfg.getDouble("abilities.ravage.radius", 5.5D);
        this.ravageMaxDamage = cfg.getDouble("abilities.ravage.max-damage", 11.0D);
        this.ravageMinDamage = cfg.getDouble("abilities.ravage.min-damage", 3.0D);
        this.ravageKnockback = cfg.getDouble("abilities.ravage.knockback", 1.4D);

        this.fearCooldown = cfg.getInt("abilities.fear-of-the-hunt.cooldown-seconds", 14);
        this.fearRange = cfg.getDouble("abilities.fear-of-the-hunt.range", 14.0D);
        this.fearDurationTicks = Math.max(20, cfg.getInt("abilities.fear-of-the-hunt.duration-ticks", 160));
        this.fearSlownessAmplifier = cfg.getInt("abilities.fear-of-the-hunt.slowness-amplifier", 1);
        this.fearJumpReduction = cfg.getDouble("abilities.fear-of-the-hunt.jump-reduction", 0.45D);
        this.fearBonusDamage = cfg.getDouble("abilities.fear-of-the-hunt.bonus-damage-multiplier", 1.35D);
        this.fearLayerBonus = cfg.getDouble("abilities.fear-of-the-hunt.per-layer-damage-bonus", 0.06D);
        this.fearCollapseKnockback = cfg.getDouble("abilities.fear-of-the-hunt.collapse-knockback", 0.95D);
        this.fearCollapseSlownessTicks = cfg.getInt("abilities.fear-of-the-hunt.collapse-slowness-ticks", 80);
        this.fearCollapseSlownessAmplifier = cfg.getInt("abilities.fear-of-the-hunt.collapse-slowness-amplifier", 1);

        this.pursuitCooldown = cfg.getInt("abilities.deadly-pursuit.cooldown-seconds", 11);
        this.pursuitForward = cfg.getDouble("abilities.deadly-pursuit.forward-power", 1.3D);
        this.pursuitUpward = cfg.getDouble("abilities.deadly-pursuit.upward-power", 0.55D);
        this.pursuitMaxAirTicks = cfg.getInt("abilities.deadly-pursuit.max-air-ticks", 45);
        this.pursuitRadius = cfg.getDouble("abilities.deadly-pursuit.radius", 6.0D);
        this.pursuitMaxDamage = cfg.getDouble("abilities.deadly-pursuit.max-damage", 9.0D);
        this.pursuitMinDamage = cfg.getDouble("abilities.deadly-pursuit.min-damage", 3.0D);
        this.pursuitKnockback = cfg.getDouble("abilities.deadly-pursuit.knockback", 1.25D);
        this.pursuitSlownessTicks = cfg.getInt("abilities.deadly-pursuit.slowness-ticks", 80);
        this.pursuitWeaknessTicks = cfg.getInt("abilities.deadly-pursuit.weakness-ticks", 100);
        this.pursuitCrackTicks = cfg.getInt("abilities.deadly-pursuit.crack-ticks", 60);

        this.bloodlustExecuteDamage = cfg.getDouble("abilities.bloodlust.execute-damage", 18.0D);
        this.bloodlustRadius = cfg.getDouble("abilities.bloodlust.radius", 7.0D);
        this.bloodlustMaxDamage = cfg.getDouble("abilities.bloodlust.aoe-max-damage", 12.0D);
        this.bloodlustMinDamage = cfg.getDouble("abilities.bloodlust.aoe-min-damage", 4.0D);
        this.bloodlustKnockback = cfg.getDouble("abilities.bloodlust.knockback", 1.7D);
        this.bloodlustWaves = Math.max(1, cfg.getInt("abilities.bloodlust.waves", 3));

        this.flickerChance = cfg.getDouble("darkness-flicker.ability-chance", 0.35D);
        this.flickerRadius = cfg.getDouble("darkness-flicker.radius", 10.0D);
        this.flickerDuration = cfg.getInt("darkness-flicker.duration-ticks", 25);

        this.selfFlickerEnabled = cfg.getBoolean("self-flicker.enabled", true);
        this.selfFlickerDuration = cfg.getInt("self-flicker.duration-ticks", 10);
        this.selfFlickerBlindness = cfg.getBoolean("self-flicker.use-blindness", false);
    }

    private static Color color(FileConfiguration cfg, String path, int r, int g, int b) {
        return Color.fromRGB(
                clamp(cfg.getInt(path + ".r", r)),
                clamp(cfg.getInt(path + ".g", g)),
                clamp(cfg.getInt(path + ".b", b)));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
