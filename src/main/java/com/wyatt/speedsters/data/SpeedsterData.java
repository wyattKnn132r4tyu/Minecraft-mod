package com.wyatt.speedsters.data;

import com.wyatt.speedsters.util.TrailColor;
import org.bukkit.Location;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/**
 * Per-player state. Everything above the "transient" divider is written to
 * players.yml; everything below it is rebuilt from scratch each session.
 */
public final class SpeedsterData {

    private final UUID uuid;

    private boolean speedster;
    private boolean powersEnabled = true;
    private int tier = 1;
    private double distanceRun;
    private TrailColor trailColor = TrailColor.GOLD;

    // ---- transient runtime state ----
    private double charge;
    private double energy = -1.0D;
    private long burnoutUntil;
    private boolean burnedOut;
    private int wallTicks;
    private int lastAmplifier = -1;
    private long lastSneakMs;
    private long dashReadyAtMs;
    private boolean sonicBoomed;
    private Location lastLocation;
    private double lastSpeed;
    private Boolean restoreAllowFlight;
    private final Deque<Location> afterimages = new ArrayDeque<>();

    public SpeedsterData(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID uuid() {
        return uuid;
    }

    public boolean isSpeedster() {
        return speedster;
    }

    public void setSpeedster(boolean speedster) {
        this.speedster = speedster;
    }

    public boolean isPowersEnabled() {
        return powersEnabled;
    }

    public void setPowersEnabled(boolean powersEnabled) {
        this.powersEnabled = powersEnabled;
    }

    public int tier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = Math.max(1, Math.min(5, tier));
    }

    public double distanceRun() {
        return distanceRun;
    }

    public void addDistanceRun(double distance) {
        this.distanceRun += distance;
    }

    public void setDistanceRun(double distanceRun) {
        this.distanceRun = distanceRun;
    }

    public TrailColor trailColor() {
        return trailColor;
    }

    public void setTrailColor(TrailColor trailColor) {
        this.trailColor = trailColor;
    }

    public double charge() {
        return charge;
    }

    public void setCharge(double charge) {
        this.charge = Math.max(0.0D, Math.min(1.0D, charge));
    }

    public double energy() {
        return energy;
    }

    public void setEnergy(double energy) {
        this.energy = energy;
    }

    public boolean isBurnedOut() {
        return burnedOut;
    }

    public void setBurnedOut(boolean burnedOut) {
        this.burnedOut = burnedOut;
    }

    public long burnoutUntil() {
        return burnoutUntil;
    }

    public void setBurnoutUntil(long burnoutUntil) {
        this.burnoutUntil = burnoutUntil;
    }

    public int wallTicks() {
        return wallTicks;
    }

    public void setWallTicks(int wallTicks) {
        this.wallTicks = wallTicks;
    }

    public int lastAmplifier() {
        return lastAmplifier;
    }

    public void setLastAmplifier(int lastAmplifier) {
        this.lastAmplifier = lastAmplifier;
    }

    public long lastSneakMs() {
        return lastSneakMs;
    }

    public void setLastSneakMs(long lastSneakMs) {
        this.lastSneakMs = lastSneakMs;
    }

    public long dashReadyAtMs() {
        return dashReadyAtMs;
    }

    public void setDashReadyAtMs(long dashReadyAtMs) {
        this.dashReadyAtMs = dashReadyAtMs;
    }

    public boolean hasSonicBoomed() {
        return sonicBoomed;
    }

    public void setSonicBoomed(boolean sonicBoomed) {
        this.sonicBoomed = sonicBoomed;
    }

    public Location lastLocation() {
        return lastLocation;
    }

    public void setLastLocation(Location lastLocation) {
        this.lastLocation = lastLocation;
    }

    public double lastSpeed() {
        return lastSpeed;
    }

    public void setLastSpeed(double lastSpeed) {
        this.lastSpeed = lastSpeed;
    }

    public Boolean restoreAllowFlight() {
        return restoreAllowFlight;
    }

    public void setRestoreAllowFlight(Boolean restoreAllowFlight) {
        this.restoreAllowFlight = restoreAllowFlight;
    }

    public Deque<Location> afterimages() {
        return afterimages;
    }

    /** Wipes momentum-related state without touching anything persistent. */
    public void resetRuntime() {
        charge = 0.0D;
        wallTicks = 0;
        lastAmplifier = -1;
        sonicBoomed = false;
        lastLocation = null;
        lastSpeed = 0.0D;
        afterimages.clear();
    }
}
