package com.wyattk.hunterswrath;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Central place for every {@link NamespacedKey} the plugin uses, so item tags and
 * attribute modifiers can never drift apart between classes.
 */
public final class Keys {

    private static NamespacedKey item;
    private static NamespacedKey markJump;
    private static NamespacedKey itemAttackDamage;
    private static NamespacedKey itemAttackSpeed;

    private Keys() {
    }

    static void init(Plugin plugin) {
        item = new NamespacedKey(plugin, "hunters_wrath");
        markJump = new NamespacedKey(plugin, "hunt_mark_weight");
        itemAttackDamage = new NamespacedKey(plugin, "wrath_attack_damage");
        itemAttackSpeed = new NamespacedKey(plugin, "wrath_attack_speed");
    }

    /** Persistent data tag stamped on the axe itself. */
    public static NamespacedKey item() {
        return item;
    }

    /** Jump strength modifier applied to a target carrying the Hunt mark. */
    public static NamespacedKey markJump() {
        return markJump;
    }

    public static NamespacedKey itemAttackDamage() {
        return itemAttackDamage;
    }

    public static NamespacedKey itemAttackSpeed() {
        return itemAttackSpeed;
    }
}
