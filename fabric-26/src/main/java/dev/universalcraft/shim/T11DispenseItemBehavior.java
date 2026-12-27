package dev.universalcraft.shim;

import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.world.item.ItemStack;

/**
 * Stands in on 26.4 for DispenseItemBehavior (class rule in tinkers11-26.rules): a code behaviour that dispenses a
 * stack and gives what is left. Bound to items by T11Dispense26.registerBehavior (see tinkers11's DESIGN.md).
 */
public interface T11DispenseItemBehavior {
    T11DispenseItemBehavior NOOP = (source, stack) -> stack;

    ItemStack dispense(BlockSource source, ItemStack stack);
}
