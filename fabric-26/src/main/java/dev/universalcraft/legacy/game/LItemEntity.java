package dev.universalcraft.legacy.game;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class LItemEntity {
    public static ItemEntity create(Level world, double x, double y, double z, ItemStack stack) {
        return new ItemEntity(world, x, y, z, stack);
    }

    public static ItemEntity create(Level world) {
        return new ItemEntity(world, 0, 0, 0, ItemStack.EMPTY);
    }

    public static ItemEntity create(Level world, double x, double y, double z) {
        return new ItemEntity(world, x, y, z, ItemStack.EMPTY);
    }

    public static void func_92058_a(ItemEntity e, ItemStack stack) {
        e.setItem(stack);
    }

    public static ItemStack func_92059_d(ItemEntity e) {
        return e.getItem();
    }

    public static void func_174869_p(ItemEntity e) {
        e.setDefaultPickUpDelay();
    }
}
