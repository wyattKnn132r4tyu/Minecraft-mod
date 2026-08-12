package com.wyattk.hunterswrath.state;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per player, per ability cooldowns. Also exposes the "worst" remaining fraction
 * so the passive aura can dim right after an activation and brighten as the
 * abilities recharge.
 */
public final class CooldownManager {

    private final Map<UUID, Map<Ability, long[]>> cooldowns = new HashMap<>();

    /** Puts an ability on cooldown for the given number of seconds. */
    public void set(UUID player, Ability ability, int seconds) {
        long now = System.currentTimeMillis();
        long duration = Math.max(0L, seconds) * 1000L;
        cooldowns.computeIfAbsent(player, id -> new EnumMap<>(Ability.class))
                .put(ability, new long[]{now, now + duration});
    }

    public boolean isReady(UUID player, Ability ability) {
        return remainingMillis(player, ability) <= 0L;
    }

    public long remainingMillis(UUID player, Ability ability) {
        Map<Ability, long[]> byAbility = cooldowns.get(player);
        if (byAbility == null) {
            return 0L;
        }
        long[] window = byAbility.get(ability);
        if (window == null) {
            return 0L;
        }
        return Math.max(0L, window[1] - System.currentTimeMillis());
    }

    public double remainingSeconds(UUID player, Ability ability) {
        return remainingMillis(player, ability) / 1000.0D;
    }

    /**
     * 0.0 when everything is charged, 1.0 the instant an ability fires. Used as
     * the dimming factor for the aura.
     */
    public double heaviestCooldownFraction(UUID player) {
        Map<Ability, long[]> byAbility = cooldowns.get(player);
        if (byAbility == null) {
            return 0.0D;
        }
        long now = System.currentTimeMillis();
        double worst = 0.0D;
        for (long[] window : byAbility.values()) {
            long total = window[1] - window[0];
            if (total <= 0L) {
                continue;
            }
            double fraction = (window[1] - now) / (double) total;
            if (fraction > worst) {
                worst = fraction;
            }
        }
        return Math.max(0.0D, Math.min(1.0D, worst));
    }

    public void clear(UUID player) {
        cooldowns.remove(player);
    }

    public void clearAll() {
        cooldowns.clear();
    }
}
