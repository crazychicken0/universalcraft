package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeRemainders;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Forge's crafting remainder calls, through Forge's per-stack hooks on Item (see ForgeRemainders). */
public final class OldRemainders {
    private OldRemainders() { }

    /** ItemStack.getCraftingRemainingItem(): the item's getCraftingRemainingItem(stack), which mods may override. */
    public static ItemStack stack(ItemStack stack) {
        return ForgeRemainders.stack(stack);
    }

    /** ItemStack.hasCraftingRemainingItem(). */
    public static boolean stackHas(ItemStack stack) {
        return ForgeRemainders.stackHas(stack);
    }

    /** Item.hasCraftingRemainingItem(): the item names a remainder. */
    public static boolean itemHas(Item item) {
        return ForgeRemainders.vanillaHas(item);
    }
}
