package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.IInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class InventoryHelper {
    public static void func_180173_a(Level world, double x, double y, double z, ItemStack stack) {
        Containers.dropItemStack(world, x, y, z, stack);
    }

    public static void func_180175_a(Level world, BlockPos pos, IInventory inventory) {
        for (int i = 0; i < inventory.func_70302_i_(); i++) func_180173_a(world, pos.getX(), pos.getY(), pos.getZ(), inventory.func_70304_b(i));
    }
}
