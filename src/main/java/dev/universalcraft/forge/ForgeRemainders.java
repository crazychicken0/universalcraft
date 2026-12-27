package dev.universalcraft.forge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's per-stack crafting remainder hooks, Item.getCraftingRemainingItem(ItemStack) and
 * hasCraftingRemainingItem(ItemStack), which a mixin adds to Item (mixin5.ForgeRemainderItemMixin). The mixin also
 * answers Fabric's per-stack remainder hook from them, so the game's recipes, furnaces and brewing ask a converted
 * mod's override as Forge's patched game did. This class holds the game's own answer, which differs per target.
 */
public final class ForgeRemainders {
    private ForgeRemainders() { }

    public interface ItemAccess {
        ItemStack getCraftingRemainingItem(ItemStack stack);

        boolean hasCraftingRemainingItem(ItemStack stack);
    }

    /** Forge's Item.hasCraftingRemainingItem(): the item names a remainder. */
    public static boolean vanillaHas(Item item) {
        return !item.getCraftingRemainder().isEmpty();
    }

    /** Forge's default Item.getCraftingRemainingItem(stack): a new stack of the item's remainder, or empty. */
    public static ItemStack vanilla(Item item) {
        return item.getCraftingRemainder().copy();
    }

    /** Forge's ItemStack.getCraftingRemainingItem(): the item's per-stack hook. */
    public static ItemStack stack(ItemStack stack) {
        return ((ItemAccess) stack.getItem()).getCraftingRemainingItem(stack);
    }

    /** Forge's ItemStack.hasCraftingRemainingItem(). */
    public static boolean stackHas(ItemStack stack) {
        return ((ItemAccess) stack.getItem()).hasCraftingRemainingItem(stack);
    }

    /** What the game asks through Fabric's hook: Forge's recipe code read the remainder only when the item said it had one. */
    public static ItemStack forFabric(ItemAccess item, ItemStack stack) {
        return item.hasCraftingRemainingItem(stack) ? item.getCraftingRemainingItem(stack) : ItemStack.EMPTY;
    }
}
