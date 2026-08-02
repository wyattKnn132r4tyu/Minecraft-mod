package com.wyatt.speedsters.power;

import com.wyatt.speedsters.SpeedstersPlugin;
import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import com.wyatt.speedsters.ui.SpeedForceBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.time.Duration;

/** The heartbeat: one tick of Speed Force per player, every server tick. */
public final class PowerManager {

    private static final int SPEED_EFFECT_DURATION = 40;
    private static final double MAX_MOMENTUM_SPEED = 1.1D;

    private final SpeedstersPlugin plugin;
    private final SpeedForceBar hud = new SpeedForceBar();
    private final TrailRenderer trails = new TrailRenderer();

    private WaterRun waterRun;
    private WallRun wallRun;
    private PhaseDash phaseDash;
    private BukkitTask task;
    private long ticks;

    public PowerManager(SpeedstersPlugin plugin) {
        this.plugin = plugin;
        rebuildPowers();
    }

    /** Re-creates the power handlers after a config reload. */
    public void rebuildPowers() {
        SpeedstersConfig config = plugin.config();
        this.waterRun = new WaterRun(config);
        this.wallRun = new WallRun(config);
        this.phaseDash = new PhaseDash(config);
    }

    public PhaseDash phaseDash() {
        return phaseDash;
    }

    public SpeedForceBar hud() {
        return hud;
    }

    public void start() {
        this.task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickAll, 1L, 1L);
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            clear(player, plugin.store().get(player.getUniqueId()));
        }
    }

    private void tickAll() {
        ticks++;
        SpeedstersConfig config = plugin.config();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            SpeedsterData data = plugin.store().get(player.getUniqueId());
            if (!isActive(player, data, config)) {
                clear(player, data);
                continue;
            }
            tickPlayer(player, data, config);
        }
    }

    /** True when this player's powers should currently be doing anything. */
    public boolean isActive(Player player) {
        return isActive(player, plugin.store().get(player.getUniqueId()), plugin.config());
    }

    private boolean isActive(Player player, SpeedsterData data, SpeedstersConfig config) {
        return data.isSpeedster()
                && data.isPowersEnabled()
                && player.hasPermission("speedsters.use")
                && !config.isWorldDisabled(player.getWorld().getName())
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead();
    }

    private void tickPlayer(Player player, SpeedsterData data, SpeedstersConfig config) {
        if (config.energyEnabled && data.energy() < 0.0D) {
            data.setEnergy(config.energyMax);
        }
        grantFlightGrace(player, data);

        double speed = measureSpeed(player, data);
        boolean running = player.isSprinting() && speed > config.chargeMinSpeed && !data.isBurnedOut();

        updateCharge(player, data, config, running);

        double extraDrain = 0.0D;
        if (!data.isBurnedOut()) {
            if (!waterRun.tick(player, data)) {
                extraDrain = wallRun.tick(player, data);
            }
            applySpeed(player, data, config);
            trails.tick(player, data);
        }

        updateEnergy(player, data, config, running, extraDrain);
        updateProgression(player, data, config, speed);
        hud.update(player, data, config);
    }

    /**
     * Wall and ceiling running push players upward in mid-air, which trips the
     * vanilla flight check. Granting (but never enabling) flight avoids the kick.
     */
    private void grantFlightGrace(Player player, SpeedsterData data) {
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
            return;
        }
        if (data.restoreAllowFlight() == null) {
            data.setRestoreAllowFlight(player.getAllowFlight());
        }
        if (!player.getAllowFlight()) {
            player.setAllowFlight(true);
        }
    }

    private double measureSpeed(Player player, SpeedsterData data) {
        Location current = player.getLocation();
        Location previous = data.lastLocation();
        double speed = 0.0D;
        if (previous != null && previous.getWorld() != null && previous.getWorld().equals(current.getWorld())) {
            double dx = current.getX() - previous.getX();
            double dz = current.getZ() - previous.getZ();
            speed = Math.sqrt(dx * dx + dz * dz);
            if (speed > 10.0D) {
                // Teleport or world change - don't count it as running.
                speed = 0.0D;
            }
        }
        data.setLastLocation(current);
        data.setLastSpeed(speed);
        return speed;
    }

    private void updateCharge(Player player, SpeedsterData data, SpeedstersConfig config, boolean running) {
        if (running) {
            double tierFactor = 0.6D + data.tier() * 0.12D;
            data.setCharge(data.charge() + config.chargeGain * tierFactor);
        } else {
            data.setCharge(data.charge() - config.chargeDecay);
        }

        if (config.sonicBoomEnabled) {
            if (data.charge() >= 1.0D && !data.hasSonicBoomed()) {
                data.setSonicBoomed(true);
                sonicBoom(player);
            } else if (data.charge() < 0.6D) {
                data.setSonicBoomed(false);
            }
        }
    }

    private void sonicBoom(Player player) {
        Location loc = player.getLocation();
        player.getWorld().playSound(loc, Sound.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.5F, 1.4F);
        player.getWorld().spawnParticle(Particle.SONIC_BOOM, loc.clone().add(0.0D, 1.0D, 0.0D), 1);
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2 / 24) * i;
            double x = Math.cos(angle) * 1.4D;
            double z = Math.sin(angle) * 1.4D;
            player.getWorld().spawnParticle(Particle.CLOUD, loc.getX() + x, loc.getY() + 0.6D, loc.getZ() + z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void applySpeed(Player player, SpeedsterData data, SpeedstersConfig config) {
        int maxAmplifier = config.baseAmplifier + config.amplifierPerTier * data.tier();
        int amplifier = (int) Math.floor(data.charge() * maxAmplifier);

        if (data.charge() < 0.15D || amplifier < 0) {
            removeSpeedEffect(player, data);
            return;
        }

        if (amplifier != data.lastAmplifier() || ticks % 20L == 0L) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, SPEED_EFFECT_DURATION,
                    amplifier, true, false, false));
            data.setLastAmplifier(amplifier);
        }

        if (config.momentumPush > 0.0D
                && data.charge() >= config.momentumPushThreshold
                && player.isSprinting()
                && data.lastSpeed() < MAX_MOMENTUM_SPEED) {
            Vector look = player.getLocation().getDirection().setY(0.0D);
            if (look.lengthSquared() > 0.0D) {
                look.normalize().multiply(config.momentumPush * data.charge());
                player.setVelocity(player.getVelocity().add(look));
            }
        }
    }

    private void removeSpeedEffect(Player player, SpeedsterData data) {
        if (data.lastAmplifier() >= 0) {
            player.removePotionEffect(PotionEffectType.SPEED);
            data.setLastAmplifier(-1);
        }
    }

    private void updateEnergy(Player player, SpeedsterData data, SpeedstersConfig config,
                              boolean running, double extraDrain) {
        if (!config.energyEnabled) {
            data.setEnergy(config.energyMax);
            data.setBurnedOut(false);
            return;
        }

        double energy = data.energy();
        if (running && data.charge() > 0.3D) {
            energy -= config.energyDrain * (0.5D + data.charge());
        } else if (!data.isBurnedOut() || data.charge() <= 0.0D) {
            energy += config.energyRegen;
        }
        energy -= extraDrain;
        energy = Math.max(0.0D, Math.min(config.energyMax, energy));
        data.setEnergy(energy);

        if (!data.isBurnedOut() && energy <= 0.0D) {
            burnout(player, data, config);
        } else if (data.isBurnedOut() && energy >= config.energyMax * config.burnoutRecoveryFraction) {
            data.setBurnedOut(false);
            player.sendActionBar(Component.text("Speed Force restored", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.5F, 1.8F);
        }
    }

    private void burnout(Player player, SpeedsterData data, SpeedstersConfig config) {
        data.setBurnedOut(true);
        data.setCharge(0.0D);
        data.setWallTicks(0);
        data.afterimages().clear();
        removeSpeedEffect(player, data);
        if (config.burnoutSlownessTicks > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                    config.burnoutSlownessTicks, 1, true, true, true));
        }
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.6F, 0.7F);
        player.showTitle(Title.title(
                Component.empty(),
                Component.text("Speed Force depleted", NamedTextColor.RED),
                Title.Times.times(Duration.ofMillis(150), Duration.ofSeconds(1), Duration.ofMillis(400))));
    }

    private void updateProgression(Player player, SpeedsterData data, SpeedstersConfig config, double speed) {
        if (!config.progressionEnabled || data.charge() < 0.5D || data.tier() >= 5) {
            return;
        }
        data.addDistanceRun(speed);
        int next = data.tier() + 1;
        if (data.distanceRun() >= config.tierThresholds[next]) {
            data.setTier(next);
            player.showTitle(Title.title(
                    Component.text("TIER " + next, NamedTextColor.GOLD),
                    Component.text(config.tierName(next), NamedTextColor.YELLOW),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
            player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.6F, 1.5F);
            player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0.0D, 1.0D, 0.0D),
                    60, 0.5D, 1.0D, 0.5D, 0.15D);
            plugin.store().saveAll();
        }
    }

    /** Strips every effect this plugin applies and restores vanilla state. */
    public void clear(Player player, SpeedsterData data) {
        removeSpeedEffect(player, data);
        hud.remove(player);
        data.resetRuntime();

        Boolean restore = data.restoreAllowFlight();
        if (restore != null) {
            GameMode mode = player.getGameMode();
            if (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE) {
                player.setAllowFlight(restore);
                player.setFlying(false);
            }
            data.setRestoreAllowFlight(null);
        }
    }
}
