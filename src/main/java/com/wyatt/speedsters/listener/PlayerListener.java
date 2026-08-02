package com.wyatt.speedsters.listener;

import com.wyatt.speedsters.SpeedstersPlugin;
import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

public final class PlayerListener implements Listener {

    private static final long DOUBLE_SNEAK_WINDOW_MS = 350L;

    private final SpeedstersPlugin plugin;

    public PlayerListener(SpeedstersPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        SpeedsterData data = plugin.store().get(event.getPlayer().getUniqueId());
        data.resetRuntime();
        if (plugin.config().energyEnabled) {
            data.setEnergy(plugin.config().energyMax);
        }
        data.setBurnedOut(false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.powers().clear(player, plugin.store().get(player.getUniqueId()));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        SpeedsterData data = plugin.store().get(event.getPlayer().getUniqueId());
        data.setLastLocation(null);
        data.setCharge(0.0D);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        SpeedsterData data = plugin.store().get(event.getPlayer().getUniqueId());
        data.resetRuntime();
        data.setBurnedOut(false);
        if (plugin.config().energyEnabled) {
            data.setEnergy(plugin.config().energyMax);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        SpeedstersConfig config = plugin.config();
        if (config.dashTrigger != SpeedstersConfig.DashTrigger.SWAP_HANDS) {
            return;
        }
        Player player = event.getPlayer();
        if (!plugin.powers().isActive(player)) {
            return;
        }
        event.setCancelled(true);
        plugin.powers().phaseDash().attempt(player, plugin.store().get(player.getUniqueId()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        SpeedstersConfig config = plugin.config();
        if (config.dashTrigger != SpeedstersConfig.DashTrigger.DOUBLE_SNEAK || !event.isSneaking()) {
            return;
        }
        Player player = event.getPlayer();
        if (!plugin.powers().isActive(player)) {
            return;
        }
        SpeedsterData data = plugin.store().get(player.getUniqueId());
        long now = System.currentTimeMillis();
        if (now - data.lastSneakMs() <= DOUBLE_SNEAK_WINDOW_MS) {
            data.setLastSneakMs(0L);
            plugin.powers().phaseDash().attempt(player, data);
        } else {
            data.setLastSneakMs(now);
        }
    }

    /**
     * Powers hand out allow-flight so wall running doesn't get players kicked;
     * this keeps them from actually flying with it.
     */
    @EventHandler(ignoreCancelled = true)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
            return;
        }
        if (!event.isFlying() || !plugin.powers().isActive(player)) {
            return;
        }
        event.setCancelled(true);
        player.setFlying(false);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL
                || !(event.getEntity() instanceof Player player)) {
            return;
        }
        SpeedstersConfig config = plugin.config();
        if (!config.noFallEnabled || !plugin.powers().isActive(player)) {
            return;
        }
        SpeedsterData data = plugin.store().get(player.getUniqueId());
        if (data.tier() >= config.noFallTier && data.charge() >= config.noFallMinCharge && !data.isBurnedOut()) {
            event.setCancelled(true);
        }
    }
}
