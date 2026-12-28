package dev.universalcraft.legacy;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public interface ISidedInventory extends IInventory {
    int[] func_180463_a(Direction side);

    boolean func_180462_a(int slot, ItemStack stack, Direction side);

    boolean func_180461_b(int slot, ItemStack stack, Direction side);
}
