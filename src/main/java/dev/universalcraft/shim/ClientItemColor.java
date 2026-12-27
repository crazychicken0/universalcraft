package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;

/**
 * ItemColor, which the game dropped in 1.21.4 for item tints in item model definitions (rule "class" in
 * client26.rules): the colour of a tinted quad of an item, by its tint index. Mods register one with
 * RegisterColorHandlersEvent.Item or ItemColors.register; {@link ClientColors} keeps them and the item renderer applies
 * them to the item's tint layers.
 */
@FunctionalInterface
public interface ClientItemColor {
    int getColor(ItemStack stack, int tintIndex);
}
