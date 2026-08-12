package com.wyattk.hunterswrath.state;

import java.util.UUID;

/** A single active Fear of the Hunt mark. */
public final class HuntMark {

    private final UUID targetId;
    private final UUID ownerId;
    private long expiresAtMillis;
    private int layers;

    public HuntMark(UUID targetId, UUID ownerId, long expiresAtMillis) {
        this.targetId = targetId;
        this.ownerId = ownerId;
        this.expiresAtMillis = expiresAtMillis;
        this.layers = 0;
    }

    public UUID targetId() {
        return targetId;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAtMillis;
    }

    public void refresh(long durationMillis) {
        this.expiresAtMillis = System.currentTimeMillis() + durationMillis;
    }

    /** Layers of accumulated weight - one per axe hit landed on the marked target. */
    public int layers() {
        return layers;
    }

    public void addLayer() {
        layers++;
    }
}
