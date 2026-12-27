package dev.universalcraft.shim;

import dev.universalcraft.world.T15ItemHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** tinkers15: calls to Item.getRarity(ItemStack) and Block.appendHoverText as 1.20.1 answered them (tinkers15.rules). */
public final class T15Items {
    private T15Items() { }

    /** Item.getRarity(ItemStack), super calls included: 1.20.1's default. */
    public static Rarity defaultRarity(Item item, ItemStack stack) {
        return T15ItemHooks.defaultRarity(stack);
    }

    /** Block.appendHoverText, super calls included: 1.20.1's Block added nothing. */
    public static void noBlockHoverText(Block block, ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
    }
}
