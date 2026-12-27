package dev.universalcraft.shim;

import com.google.common.collect.Multimap;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * hooks26: calls to two 1.20.1 Item methods the game lost, super calls included, answered as 1.20.1's Item did (mods'
 * overrides become universalcraft$ hooks, see hooks26.rules).
 */
public final class H26Items {
    private H26Items() { }

    /** Item.getDescriptionId(ItemStack): 1.20.1 gave the item's description id. */
    public static String descriptionId(Item item, ItemStack stack) {
        return item.getDescriptionId();
    }

    /** Item.getDefaultAttributeModifiers(EquipmentSlot): the item's own modifiers for the slot. */
    public static Multimap<Attribute, AttributeModifier> defaultModifiers(Item item, EquipmentSlot slot) {
        return H26Hooks.defaultModifiers(item, slot);
    }
}