package com.wyattk.hunterswrath.listener;

import com.wyattk.hunterswrath.HuntersWrathPlugin;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.WrathItem;
import com.wyattk.hunterswrath.combat.AbilityDamage;
import com.wyattk.hunterswrath.fx.Flicker;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import com.wyattk.hunterswrath.state.HuntMark;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.util.Vector;

import java.util.UUID;

/**
 * Everything that keys off a landed axe hit: Ruin stacking, the Fear of the Hunt
 * damage bonus, and the Bloodlust execution.
 */
public final class CombatListener implements Listener {

    private final HuntersWrathPlugin plugin;

    public CombatListener(HuntersWrathPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        // Shockwave damage must not feed back into the stack system.
        if (AbilityDamage.isInternal()) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        if (!WrathItem.isHolding(player)) {
            return;
        }

        Settings settings = plugin.settings();
        UUID id = player.getUniqueId();
        plugin.recordHit(id);

        HuntMark mark = plugin.marks().get(victim.getUniqueId());
        boolean markedByUs = mark != null && mark.ownerId().equals(id);
        if (markedByUs) {
            event.setDamage(event.getDamage() * plugin.marks().damageMultiplier(mark));
            plugin.marks().addLayer(victim);
        }

        if (plugin.ruin().isCharged(id)) {
            plugin.ruin().consume(id);
            plugin.bloodlust().execute(player, victim, event);
        } else {
            int stacks = plugin.ruin().addStack(id);
            Sfx.stack(player.getLocation(), stacks, plugin.ruin().maxStacks());
            if (stacks >= plugin.ruin().maxStacks()) {
                Sfx.charged(player.getLocation());
                Flicker.selfFragments(player, settings);
            }
            impactFragments(victim, settings, stacks, markedByUs);
        }

        if (Fx.chance(settings.flickerChance * 0.4D)) {
            Flicker.nearby(victim.getLocation(), player, settings.flickerRadius * 0.6D,
                    settings.flickerChance, settings.flickerDuration);
        }
    }

    /** Black-and-white shards thrown off the point of contact. */
    private void impactFragments(LivingEntity victim, Settings settings, int stacks, boolean marked) {
        Location point = victim.getLocation().add(0.0D, victim.getHeight() * 0.6D, 0.0D);
        int count = 6 + stacks * 3 + (marked ? 8 : 0);
        float size = (marked ? 1.5F : 1.1F) + stacks * 0.1F;
        for (int i = 0; i < count; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.1D, 0.45D));
            boolean dark = Fx.chance(settings.auraBlackChance);
            Fx.dust(point.clone(), dark ? settings.black : settings.warmWhite, dark ? size : size * 0.75F, direction);
        }
        if (stacks >= 3 || marked) {
            Fx.square(point, 0.4D + stacks * 0.07D, settings.black, size, 4, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        plugin.marks().detonate(event.getEntity());
    }
}
