package com.wyattk.hunterswrath.state;

import com.wyattk.hunterswrath.Keys;
import com.wyattk.hunterswrath.Settings;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fear of the Hunt. Holds every live mark, draws the mark above the target's
 * head, keeps them weighed down, and resolves the mark either by expiry
 * (collapse) or by the target dying (detonation).
 */
public final class MarkManager {

    private final Settings settings;
    private final Map<UUID, HuntMark> marks = new HashMap<>();
    private int renderPhase;

    public MarkManager(Settings settings) {
        this.settings = settings;
    }

    public HuntMark get(UUID targetId) {
        return marks.get(targetId);
    }

    public boolean isMarkedBy(UUID targetId, UUID ownerId) {
        HuntMark mark = marks.get(targetId);
        return mark != null && mark.ownerId().equals(ownerId);
    }

    /** Applies a fresh mark, or refreshes the duration of an existing one. */
    public void apply(Player owner, LivingEntity target) {
        long duration = settings.fearDurationTicks * 50L;
        HuntMark existing = marks.get(target.getUniqueId());
        if (existing != null && existing.ownerId().equals(owner.getUniqueId())) {
            existing.refresh(duration);
        } else if (existing != null) {
            // A different hunter takes the mark over, inheriting the weight already stacked on it.
            HuntMark replacement = new HuntMark(target.getUniqueId(), owner.getUniqueId(),
                    System.currentTimeMillis() + duration);
            for (int i = 0; i < existing.layers(); i++) {
                replacement.addLayer();
            }
            marks.put(target.getUniqueId(), replacement);
        } else {
            marks.put(target.getUniqueId(), new HuntMark(target.getUniqueId(), owner.getUniqueId(),
                    System.currentTimeMillis() + duration));
        }
        applyWeight(target);
        Sfx.markApplied(target.getLocation());
        burst(target.getLocation().add(0.0D, target.getHeight() * 0.6D, 0.0D), 1.0D, 18);
    }

    /** Adds a layer of weight after a landed axe hit and bursts larger particles. */
    public void addLayer(LivingEntity target) {
        HuntMark mark = marks.get(target.getUniqueId());
        if (mark == null) {
            return;
        }
        mark.addLayer();
        Location body = target.getLocation().add(0.0D, target.getHeight() * 0.55D, 0.0D);
        int density = 10 + mark.layers() * 4;
        for (int i = 0; i < density; i++) {
            Vector drift = new Vector(Fx.random(-0.16D, 0.16D), Fx.random(-0.05D, 0.22D), Fx.random(-0.16D, 0.16D));
            Location point = body.clone().add(Fx.random(-0.5D, 0.5D), Fx.random(-0.6D, 0.6D), Fx.random(-0.5D, 0.5D));
            Fx.dust(point, Fx.chance(0.85D) ? settings.black : settings.offWhite, 1.5F + mark.layers() * 0.12F, drift);
        }
        Fx.square(body, 0.75D + mark.layers() * 0.08D, settings.black, 1.5F, 4, null);
    }

    /** Bonus multiplier the owner's axe hits get against this target. */
    public double damageMultiplier(HuntMark mark) {
        return settings.fearBonusDamage + mark.layers() * settings.fearLayerBonus;
    }

    /** Drives rendering plus expiry. Called on a short repeating timer. */
    public void tick() {
        renderPhase++;
        if (marks.isEmpty()) {
            return;
        }
        List<UUID> finished = new ArrayList<>();
        for (Map.Entry<UUID, HuntMark> entry : marks.entrySet()) {
            HuntMark mark = entry.getValue();
            LivingEntity target = resolve(entry.getKey());
            if (target == null || target.isDead()) {
                finished.add(entry.getKey());
                if (target != null) {
                    clearWeight(target);
                }
                continue;
            }
            if (mark.isExpired()) {
                finished.add(entry.getKey());
                collapse(target, mark);
                continue;
            }
            render(target, mark);
            if (renderPhase % 5 == 0) {
                applyWeight(target);
            }
        }
        finished.forEach(marks::remove);
    }

    /** The dense black sigil that hangs over the target and follows them around. */
    private void render(LivingEntity target, HuntMark mark) {
        Location head = target.getLocation().add(0.0D, target.getHeight() + 0.55D, 0.0D);

        Fx.square(head, 0.34D, settings.black, 1.1F, 4, null);
        for (int i = 0; i < 5; i++) {
            Location point = head.clone().add(Fx.random(-0.3D, 0.3D), Fx.random(-0.18D, 0.18D), Fx.random(-0.3D, 0.3D));
            Fx.dust(point, settings.black, 1.3F);
        }
        if (Fx.chance(0.25D)) {
            Fx.dust(head.clone().add(Fx.random(-0.25D, 0.25D), 0.0D, Fx.random(-0.25D, 0.25D)),
                    settings.offWhite, 0.8F);
        }

        // Each landed hit adds another band of weight around the body.
        double bodyHeight = Math.max(0.6D, target.getHeight());
        for (int layer = 0; layer < mark.layers(); layer++) {
            double y = bodyHeight * (0.2D + 0.6D * ((layer % 4) / 4.0D));
            Location band = target.getLocation().add(0.0D, y, 0.0D);
            Fx.ring(band, 0.45D + layer * 0.03D, 4, settings.black, 1.0F,
                    new Vector(0.0D, -0.03D, 0.0D));
        }
    }

    /** Mark expired without the target dying: the stored weight caves in. */
    private void collapse(LivingEntity target, HuntMark mark) {
        clearWeight(target);
        Location center = target.getLocation().add(0.0D, target.getHeight() * 0.5D, 0.0D);

        Player owner = Bukkit.getPlayer(mark.ownerId());
        Vector push;
        if (owner != null && owner.getWorld().equals(target.getWorld())) {
            push = target.getLocation().toVector().subtract(owner.getLocation().toVector());
        } else {
            push = target.getLocation().getDirection().multiply(-1.0D);
        }
        push.setY(0.0D);
        if (push.lengthSquared() < 1.0E-4D) {
            push = new Vector(1.0D, 0.0D, 0.0D);
        }
        push.normalize().multiply(settings.fearCollapseKnockback * (1.0D + mark.layers() * 0.07D));
        push.setY(0.42D);
        target.setVelocity(push);

        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                settings.fearCollapseSlownessTicks, settings.fearCollapseSlownessAmplifier, false, true, true));

        Sfx.collapse(center, 1.0F);
        burst(center, 1.3D + mark.layers() * 0.1D, 34 + mark.layers() * 6);
    }

    /** Target died while marked: everything detonates at once. */
    public void detonate(LivingEntity target) {
        HuntMark mark = marks.remove(target.getUniqueId());
        if (mark == null) {
            return;
        }
        clearWeight(target);
        Location center = target.getLocation().add(0.0D, target.getHeight() * 0.5D, 0.0D);
        Sfx.collapse(center, 1.4F);
        Sfx.deepImpact(center, 0.8F);

        int density = 60 + mark.layers() * 14;
        for (int i = 0; i < density; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.25D, 0.95D));
            boolean dark = Fx.chance(0.8D);
            Fx.dust(center.clone().add(direction.clone().multiply(0.4D)),
                    dark ? settings.black : settings.warmWhite,
                    dark ? 2.0F : 1.4F,
                    direction);
        }
        for (int i = 0; i < 4; i++) {
            Fx.square(center, 0.6D + i * 0.35D, settings.black, 1.7F, 5, null);
        }
        Fx.ring(center, 1.4D, 26, settings.offWhite, 1.1F, new Vector(0.0D, 0.08D, 0.0D));
    }

    private void burst(Location center, double scale, int density) {
        for (int i = 0; i < density; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.12D, 0.55D) * scale);
            boolean dark = Fx.chance(0.85D);
            Fx.dust(center.clone(), dark ? settings.black : settings.offWhite, dark ? 1.6F : 1.1F, direction);
        }
        Fx.square(center, 0.7D * scale, settings.black, 1.5F, 5, null);
    }

    private void applyWeight(LivingEntity target) {
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30,
                Math.max(0, settings.fearSlownessAmplifier), false, false, false));

        AttributeInstance jump = target.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump == null || hasWeightModifier(jump)) {
            return;
        }
        jump.addModifier(new AttributeModifier(Keys.markJump(),
                -Math.abs(settings.fearJumpReduction), AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    private boolean hasWeightModifier(AttributeInstance instance) {
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (Keys.markJump().equals(modifier.getKey())) {
                return true;
            }
        }
        return false;
    }

    private void clearWeight(LivingEntity target) {
        AttributeInstance jump = target.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump == null) {
            return;
        }
        for (AttributeModifier modifier : new ArrayList<>(jump.getModifiers())) {
            if (Keys.markJump().equals(modifier.getKey())) {
                jump.removeModifier(modifier);
            }
        }
    }

    private LivingEntity resolve(UUID id) {
        Entity entity = Bukkit.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    /** Drops every mark, used on plugin shutdown so no attribute modifier leaks. */
    public void clearAll() {
        for (UUID id : new ArrayList<>(marks.keySet())) {
            LivingEntity target = resolve(id);
            if (target != null) {
                clearWeight(target);
            }
        }
        marks.clear();
    }

    public void remove(UUID targetId) {
        HuntMark mark = marks.remove(targetId);
        if (mark == null) {
            return;
        }
        LivingEntity target = resolve(targetId);
        if (target != null) {
            clearWeight(target);
        }
    }
}
