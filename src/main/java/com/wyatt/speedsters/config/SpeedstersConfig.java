package com.wyatt.speedsters.config;

import com.wyatt.speedsters.SpeedstersPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Typed snapshot of config.yml, rebuilt on /speedster reload. */
public final class SpeedstersConfig {

    public enum DashTrigger {
        SWAP_HANDS,
        DOUBLE_SNEAK
    }

    private final SpeedstersPlugin plugin;

    public Set<String> disabledWorlds = new HashSet<>();

    public boolean bossBar;
    public boolean actionBar;

    public double chargeGain;
    public double chargeDecay;
    public double chargeMinSpeed;

    public int baseAmplifier;
    public int amplifierPerTier;
    public double momentumPush;
    public double momentumPushThreshold;

    public boolean energyEnabled;
    public double energyMax;
    public double energyDrain;
    public double energyRegen;
    public double wallRunDrain;
    public double ceilingRunDrain;
    public int burnoutSlownessTicks;
    public double burnoutRecoveryFraction;

    public boolean waterRunEnabled;
    public int waterRunTier;
    public double waterRunMinCharge;

    public boolean wallRunEnabled;
    public int wallRunTier;
    public double wallRunMinCharge;
    public int wallRunMaxTicks;
    public double wallRunClimbSpeed;

    public boolean ceilingRunEnabled;
    public int ceilingRunTier;
    public double ceilingRunMinCharge;

    public boolean dashEnabled;
    public int dashTier;
    public DashTrigger dashTrigger;
    public double dashDistance;
    public long dashCooldownMs;
    public double dashEnergyCost;
    public Set<Material> dashBlacklist = EnumSet.noneOf(Material.class);

    public boolean noFallEnabled;
    public int noFallTier;
    public double noFallMinCharge;

    public boolean sonicBoomEnabled;

    public boolean progressionEnabled;
    public final double[] tierThresholds = new double[6];

    public final String[] tierNames = new String[6];

    public SpeedstersConfig(SpeedstersPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration c = plugin.getConfig();

        disabledWorlds = new HashSet<>();
        for (String world : c.getStringList("disabled-worlds")) {
            if (world != null && !world.isBlank()) {
                disabledWorlds.add(world.toLowerCase(Locale.ROOT));
            }
        }

        bossBar = c.getBoolean("hud.boss-bar", true);
        actionBar = c.getBoolean("hud.action-bar", true);

        chargeGain = c.getDouble("charge.gain-per-tick", 0.012D);
        chargeDecay = c.getDouble("charge.decay-per-tick", 0.05D);
        chargeMinSpeed = c.getDouble("charge.min-speed", 0.05D);

        baseAmplifier = c.getInt("speed.base-amplifier", 1);
        amplifierPerTier = c.getInt("speed.amplifier-per-tier", 1);
        momentumPush = c.getDouble("speed.momentum-push", 0.06D);
        momentumPushThreshold = c.getDouble("speed.momentum-push-threshold", 0.6D);

        energyEnabled = c.getBoolean("energy.enabled", true);
        energyMax = Math.max(1.0D, c.getDouble("energy.maximum", 100.0D));
        energyDrain = c.getDouble("energy.drain-per-tick", 0.28D);
        energyRegen = c.getDouble("energy.regen-per-tick", 0.9D);
        wallRunDrain = c.getDouble("energy.wall-run-drain", 0.6D);
        ceilingRunDrain = c.getDouble("energy.ceiling-run-drain", 1.4D);
        burnoutSlownessTicks = c.getInt("energy.burnout-slowness-ticks", 60);
        burnoutRecoveryFraction = c.getDouble("energy.burnout-recovery-fraction", 0.3D);

        waterRunEnabled = c.getBoolean("powers.water-run.enabled", true);
        waterRunTier = c.getInt("powers.water-run.tier", 2);
        waterRunMinCharge = c.getDouble("powers.water-run.min-charge", 0.45D);

        wallRunEnabled = c.getBoolean("powers.wall-run.enabled", true);
        wallRunTier = c.getInt("powers.wall-run.tier", 3);
        wallRunMinCharge = c.getDouble("powers.wall-run.min-charge", 0.5D);
        wallRunMaxTicks = c.getInt("powers.wall-run.max-ticks", 45);
        wallRunClimbSpeed = c.getDouble("powers.wall-run.climb-speed", 0.34D);

        ceilingRunEnabled = c.getBoolean("powers.ceiling-run.enabled", true);
        ceilingRunTier = c.getInt("powers.ceiling-run.tier", 5);
        ceilingRunMinCharge = c.getDouble("powers.ceiling-run.min-charge", 0.85D);

        dashEnabled = c.getBoolean("powers.phase-dash.enabled", true);
        dashTier = c.getInt("powers.phase-dash.tier", 4);
        dashTrigger = parseTrigger(c.getString("powers.phase-dash.trigger", "SWAP_HANDS"));
        dashDistance = c.getDouble("powers.phase-dash.distance", 7.0D);
        dashCooldownMs = c.getLong("powers.phase-dash.cooldown-ms", 2500L);
        dashEnergyCost = c.getDouble("powers.phase-dash.energy-cost", 18.0D);
        dashBlacklist = EnumSet.noneOf(Material.class);
        for (String raw : c.getStringList("powers.phase-dash.blacklist")) {
            Material material = Material.matchMaterial(raw);
            if (material == null) {
                plugin.getLogger().warning("Unknown material in phase-dash blacklist: " + raw);
                continue;
            }
            dashBlacklist.add(material);
        }

        noFallEnabled = c.getBoolean("powers.no-fall-damage.enabled", true);
        noFallTier = c.getInt("powers.no-fall-damage.tier", 4);
        noFallMinCharge = c.getDouble("powers.no-fall-damage.min-charge", 0.4D);

        sonicBoomEnabled = c.getBoolean("powers.sonic-boom.enabled", true);

        progressionEnabled = c.getBoolean("progression.enabled", true);
        double[] defaults = {0.0D, 0.0D, 500.0D, 1500.0D, 4000.0D, 10000.0D};
        for (int tier = 2; tier <= 5; tier++) {
            tierThresholds[tier] = c.getDouble("progression.thresholds.tier-" + tier, defaults[tier]);
        }

        String[] nameDefaults = {"", "Initiate", "Streak", "Blur", "Sonic", "Speed Force Conduit"};
        for (int tier = 1; tier <= 5; tier++) {
            tierNames[tier] = c.getString("tier-names." + tier, nameDefaults[tier]);
        }
    }

    private DashTrigger parseTrigger(String raw) {
        try {
            return DashTrigger.valueOf(String.valueOf(raw).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Unknown phase-dash trigger '" + raw + "', falling back to SWAP_HANDS.");
            return DashTrigger.SWAP_HANDS;
        }
    }

    public boolean isWorldDisabled(String worldName) {
        return disabledWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    public String tierName(int tier) {
        if (tier < 1 || tier > 5) {
            return "Unknown";
        }
        return tierNames[tier];
    }
}
