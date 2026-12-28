package dev.universalcraft.shim;

import net.minecraft.world.item.Item;

/** BowlFoodItem, gone from the game (bowls are a food's remainder now): no item of the game is one. */
public class C27BowlFoodItem extends Item {
    public C27BowlFoodItem(Item.Properties properties) {
        super(properties);
    }

    /** As 1.20.1 had it: eating one leaves a bowl. */
    @Override
    public net.minecraft.world.item.ItemStack finishUsingItem(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level,
                                                              net.minecraft.world.entity.LivingEntity eater) {
        net.minecraft.world.item.ItemStack left = super.finishUsingItem(stack, level, eater);
        return eater instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().instabuild
                ? left : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOWL);
    }
}