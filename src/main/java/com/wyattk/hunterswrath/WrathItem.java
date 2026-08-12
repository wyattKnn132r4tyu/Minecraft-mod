package com.wyattk.hunterswrath;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Builds and recognises the Hunter's Wrath axe. */
public final class WrathItem {

    private static final TextColor ASH = TextColor.color(0xBFBFB8);
    private static final TextColor SOOT = TextColor.color(0x5A5A5A);
    private static final TextColor EMBER = TextColor.color(0x9E2B2B);

    private final Settings settings;

    public WrathItem(Settings settings) {
        this.settings = settings;
    }

    public ItemStack create() {
        ItemStack stack = new ItemStack(settings.itemMaterial);
        ItemMeta meta = stack.getItemMeta();

        meta.displayName(Component.text("Hunter's Wrath", EMBER)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));

        meta.lore(buildLore());
        meta.setUnbreakable(settings.itemUnbreakable);
        meta.setEnchantmentGlintOverride(Boolean.TRUE);

        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(
                Keys.itemAttackDamage(),
                settings.itemAttackDamage,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND));
        meta.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(
                Keys.itemAttackSpeed(),
                settings.itemAttackSpeed - 4.0D,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND));

        meta.getPersistentDataContainer().set(Keys.item(), PersistentDataType.BYTE, (byte) 1);

        stack.setItemMeta(meta);
        return stack;
    }

    private List<Component> buildLore() {
        List<Component> lore = new ArrayList<>();
        lore.add(flavour("Forged for the relentless hunter."));
        lore.add(flavour("A mighty axe that strikes with savage force."));
        lore.add(flavour("Its edge grows deadlier with every hunt,"));
        lore.add(flavour("and no beast can escape its wrath."));
        lore.add(Component.empty());
        lore.add(Component.text("“The hunt ends when the blood runs cold.”", SOOT)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(ability("Ravage", "Right Click"));
        lore.add(ability("Fear of the Hunt", "Sneak + Right Click"));
        lore.add(ability("Deadly Pursuit", "Offhand Key"));
        lore.add(ability("Bloodlust", "5 Ruin stacks, next hit"));
        lore.add(Component.text("Hex: ", SOOT).decoration(TextDecoration.ITALIC, false)
                .append(Component.text("Mark of the Hunt", ASH)));
        return lore;
    }

    private Component flavour(String text) {
        return Component.text(text, ASH).decoration(TextDecoration.ITALIC, false);
    }

    private Component ability(String name, String trigger) {
        return Component.text(name, NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text(" — " + trigger, SOOT));
    }

    /** True when the stack carries the Hunter's Wrath persistent tag. */
    public static boolean is(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer container = stack.getItemMeta().getPersistentDataContainer();
        return container.has(Keys.item(), PersistentDataType.BYTE);
    }

    /** True when the player is holding the axe in their main hand. */
    public static boolean isHolding(Player player) {
        return is(player.getInventory().getItemInMainHand());
    }
}
