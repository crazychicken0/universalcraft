package dev.universalcraft.legacy.game;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class LItemEntity {
    public static ItemEntity create(Level world, double x, double y, double z, ItemStack stack) {
        return new ItemEntity(world, x, y, z, stack);
    }

    public static void func_174869_p(ItemEntity e) {
        e.setDefaultPickUpDelay();
    }
}
