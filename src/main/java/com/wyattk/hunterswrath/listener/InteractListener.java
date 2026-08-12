package com.wyattk.hunterswrath.listener;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.WrathItem;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import com.wyattk.hunterswrath.state.Ability;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.UUID;

/** Turns player input into ability activations. */
public final class InteractListener implements Listener {

    private static final TextColor DENIED = TextColor.color(0x8A8A82);

    private final HuntersWrathPlugin plugin;

    public InteractListener(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        if (!WrathItem.isHolding(player)) {
            return;
        }
        Action action = event.getAction();

        if (action == Action.LEFT_CLICK_AIR) {
            handleMiss(player);
            return;
        }
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        // Leave chests, doors and the like alone so the axe does not lock the
        // player out of ordinary interaction.
        if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable() && !player.isSneaking()) {
            return;
        }

        // Stop the vanilla axe behaviour (stripping, path making) from firing too.
        event.setCancelled(true);

        if (player.isSneaking()) {
            castFear(player, null);
        } else {
            castRavage(player);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        if (!WrathItem.isHolding(player) || !player.isSneaking()) {
            return;
        }
        if (!(event.getRightClicked() instanceof LivingEntity target)) {
            return;
        }
        event.setCancelled(true);
        castFear(player, target);
    }

    /** The offhand key launches Deadly Pursuit instead of swapping the axe away. */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!WrathItem.is(event.getOffHandItem()) && !WrathItem.is(event.getMainHandItem())) {
            return;
        }
        event.setCancelled(true);

        if (!WrathItem.isHolding(player)) {
            return;
        }
        if (!ready(player, Ability.DEADLY_PURSUIT)) {
            return;
        }
        plugin.deadlyPursuit().cast(player);
    }

    /** Swing trails: heavier and longer the more Ruin is stacked up. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) {
            return;
        }
        Player player = event.getPlayer();
        if (!WrathItem.isHolding(player)) {
            return;
        }
        Settings settings = plugin.settings();
        int stacks = plugin.ruin().stacks(player.getUniqueId());

        Vector direction = player.getLocation().getDirection();
        Vector side = direction.clone().crossProduct(new Vector(0.0D, 1.0D, 0.0D));
        if (side.lengthSquared() < 1.0E-6D) {
            // Looking straight up or down leaves no sideways axis to sweep along.
            side = new Vector(1.0D, 0.0D, 0.0D);
        }
        side.normalize();
        int points = 6 + stacks * 3;
        double reach = 1.1D + stacks * 0.18D;

        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double angle = Math.toRadians(-55.0D + 110.0D * t);
            Vector offset = direction.clone().multiply(Math.cos(angle))
                    .add(side.clone().multiply(Math.sin(angle)))
                    .multiply(reach);
            offset.setY(offset.getY() + 0.4D - t * 0.9D);
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(player.getEyeLocation().add(offset),
                    dark ? settings.black : settings.offWhite,
                    (float) ((dark ? 1.0F : 0.75F) * (1.0D + stacks * 0.22D)));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        plugin.forget(id);
    }

    private void castRavage(Player player) {
        if (!ready(player, Ability.RAVAGE)) {
            return;
        }
        plugin.ravage().cast(player);
    }

    private void castFear(Player player, LivingEntity explicitTarget) {
        if (!ready(player, Ability.FEAR_OF_THE_HUNT)) {
            return;
        }
        boolean landed = explicitTarget == null
                ? plugin.fearOfTheHunt().cast(player)
                : plugin.fearOfTheHunt().cast(player, explicitTarget);
        if (!landed) {
            Sfx.denied(player.getLocation());
            plugin.notify(player, Component.text("No prey in sight.", DENIED));
        }
    }

    /**
     * A swing that connects with nothing collapses the stacks. Checked a tick
     * later so a swing that did land a hit is not mistaken for a miss.
     */
    private void handleMiss(Player player) {
        if (!plugin.settings().ruinResetOnMiss) {
            return;
        }
        UUID id = player.getUniqueId();
        if (plugin.ruin().stacks(id) <= 0) {
            return;
        }
        long swingMillis = System.currentTimeMillis();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || plugin.ruin().stacks(id) <= 0) {
                return;
            }
            if (Math.abs(swingMillis - plugin.lastHit(id)) <= 80L) {
                return;
            }
            plugin.ruin().collapse(player);
        });
    }

    private boolean ready(Player player, Ability ability) {
        UUID id = player.getUniqueId();
        if (plugin.cooldowns().isReady(id, ability)) {
            return true;
        }
        double remaining = plugin.cooldowns().remainingSeconds(id, ability);
        Sfx.denied(player.getLocation());
        plugin.notify(player, Component.text(
                String.format(Locale.ROOT, "%s recharging — %.1fs", ability.displayName(), remaining), DENIED));
        return false;
    }
}
