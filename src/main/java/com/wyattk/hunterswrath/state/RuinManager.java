package com.wyattk.hunterswrath.state;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Hex: Mark of the Hunt. Consecutive axe hits inside a short window stack Ruin;
 * missing a swing or waiting too long collapses the accumulated weight and
 * resets back to zero.
 */
public final class RuinManager {

    /** Notified whenever stacks are lost so the visuals can play the collapse burst. */
    public interface CollapseHandler {
        void onCollapse(Player player, int lostStacks);
    }

    private static final class Stack {
        int count;
        long lastHitMillis;
    }

    private final Map<UUID, Stack> stacks = new HashMap<>();
    private final int maxStacks;
    private final long decayMillis;
    private CollapseHandler collapseHandler = (player, lost) -> {
    };

    public RuinManager(int maxStacks, int decayTicks) {
        this.maxStacks = maxStacks;
        this.decayMillis = decayTicks * 50L;
    }

    public void setCollapseHandler(CollapseHandler handler) {
        this.collapseHandler = handler;
    }

    public int maxStacks() {
        return maxStacks;
    }

    public int stacks(UUID player) {
        Stack stack = stacks.get(player);
        return stack == null ? 0 : stack.count;
    }

    public boolean isCharged(UUID player) {
        return stacks(player) >= maxStacks;
    }

    /** Registers a landed axe hit. Returns the new stack count. */
    public int addStack(UUID player) {
        Stack stack = stacks.computeIfAbsent(player, id -> new Stack());
        stack.lastHitMillis = System.currentTimeMillis();
        if (stack.count < maxStacks) {
            stack.count++;
        }
        return stack.count;
    }

    /** Keeps the decay window alive without granting a stack. */
    public void refresh(UUID player) {
        Stack stack = stacks.get(player);
        if (stack != null) {
            stack.lastHitMillis = System.currentTimeMillis();
        }
    }

    /** Silently drops the stacks - used when Bloodlust consumes them. */
    public void consume(UUID player) {
        stacks.remove(player);
    }

    /** Drops the stacks and plays the collapse burst if there was anything to lose. */
    public void collapse(Player player) {
        Stack stack = stacks.remove(player.getUniqueId());
        if (stack == null || stack.count <= 0) {
            return;
        }
        collapseHandler.onCollapse(player, stack.count);
    }

    /**
     * Expires stale stacks. Called on a timer; the resolver hands back the online
     * player for a uuid, or null when they are gone.
     */
    public void tickDecay(java.util.function.Function<UUID, Player> resolver) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Stack>> iterator = stacks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Stack> entry = iterator.next();
            Stack stack = entry.getValue();
            if (now - stack.lastHitMillis < decayMillis) {
                continue;
            }
            iterator.remove();
            Player player = resolver.apply(entry.getKey());
            if (player != null && stack.count > 0) {
                collapseHandler.onCollapse(player, stack.count);
            }
        }
    }

    public void clear(UUID player) {
        stacks.remove(player);
    }

    public void clearAll() {
        stacks.clear();
    }
}
