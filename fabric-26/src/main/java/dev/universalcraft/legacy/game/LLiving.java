package dev.universalcraft.legacy.game;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class LLiving {
    public static ItemStack func_184586_b(LivingEntity e, InteractionHand hand) {
        return e.getItemInHand(hand);
    }

    public static ItemStack func_184614_ca(LivingEntity e) {
        return e.getMainHandItem();
    }

    public static void func_184611_a(LivingEntity e, InteractionHand hand, ItemStack stack) {
        e.setItemInHand(hand, stack);
    }

    public static java.util.Random func_70681_au(LivingEntity e) {
        return new java.util.Random(e.getRandom().nextLong());
    }
}
