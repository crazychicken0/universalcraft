package dev.universalcraft.legacy.forge.common;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ForgeHooks {
    public static ItemStack getContainerItem(ItemStack stack) {
        return dev.universalcraft.legacy.Item.of(stack.getItem()).getContainerItem(stack);
    }

    /** Only known while a mod's own recipe is being crafted, which is not supported yet. */
    public static Player getCraftingPlayer() {
        return null;
    }
}
