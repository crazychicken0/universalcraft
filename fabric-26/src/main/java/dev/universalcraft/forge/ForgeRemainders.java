package dev.universalcraft.forge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * The 26.4 copy (see main's): the item's remainder is a template here, null when there is none, and Fabric's hook is
 * FabricItem.getCraftingRemainder(ItemStack), which answers with a template too.
 */
public final class ForgeRemainders {
    private ForgeRemainders() { }

    public interface ItemAccess {
        ItemStack getCraftingRemainingItem(ItemStack stack);

        boolean hasCraftingRemainingItem(ItemStack stack);
    }

    public static boolean vanillaHas(Item item) {
        return item.getCraftingRemainder() != null;
    }

    public static ItemStack vanilla(Item item) {
        ItemStackTemplate left = item.getCraftingRemainder();
        return left == null ? ItemStack.EMPTY : left.create();
    }

    public static ItemStack stack(ItemStack stack) {
        return ((ItemAccess) stack.getItem()).getCraftingRemainingItem(stack);
    }

    public static boolean stackHas(ItemStack stack) {
        return ((ItemAccess) stack.getItem()).hasCraftingRemainingItem(stack);
    }

    public static ItemStack forFabric(ItemAccess item, ItemStack stack) {
        return item.hasCraftingRemainingItem(stack) ? item.getCraftingRemainingItem(stack) : ItemStack.EMPTY;
    }

    /** The answer for Fabric's hook: null for none, as the game's own field. */
    public static ItemStackTemplate template(ItemAccess item, ItemStack stack) {
        ItemStack left = forFabric(item, stack);
        return left.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(left);
    }
}
