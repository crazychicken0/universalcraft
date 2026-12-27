package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers21 (26.4): 1.20.1's overridable BlockItem.updateCustomBlockEntityTag (T21BlockItemMixin). */
public interface T21BlockItemHook {
    boolean universalcraft$updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack, BlockState state);
}