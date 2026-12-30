package dev.universalcraft.shim;

import com.google.common.collect.Multimap;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * hooks26: calls to 1.20.1/1.21.1 Item methods the game lost or made final, super calls included, answered as the older
 * Item did (mods' overrides become universalcraft$ hooks, see hooks26.rules and hooks26-26.rules).
 */
public final class H26Items {
    private H26Items() { }

    /** Item.getDescriptionId(ItemStack): 1.20.1 gave the item's description id. */
    public static String descriptionId(Item item, ItemStack stack) {
        return item.getDescriptionId();
    }

    /** Item.getDescriptionId(): returns the item's description id (for super calls after adapt). */
    public static String plainDescriptionId(Item item) {
        return item.getDescriptionId();
    }

    /** Item.getOrCreateDescriptionId(): item.<namespace>.<path> for registered items, else getDescriptionId(). */
    public static String orCreateDescriptionId(Item item) {
        return BuiltInRegistries.ITEM.getResourceKey(item)
                .map(k -> "item." + k.identifier().getNamespace() + "." + k.identifier().getPath())
                .orElseGet(item::getDescriptionId);
    }

    /** Item.getDefaultAttributeModifiers(EquipmentSlot): the item's own modifiers for the slot. */
    public static Multimap<Attribute, AttributeModifier> defaultModifiers(Item item, EquipmentSlot slot) {
        return H26Hooks.defaultModifiers(item, slot);
    }
}
