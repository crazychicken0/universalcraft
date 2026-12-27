package dev.universalcraft.shim;

import dev.universalcraft.forge.T21BlockItemHook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers21 (26.4): calls of 1.20.1's instance BlockItem.updateCustomBlockEntityTag. */
public final class T21Blocks26 {
    private T21Blocks26() {
    }

    public static boolean updateCustomBlockEntityTag(BlockItem item, BlockPos pos, Level level, Player player, ItemStack stack, BlockState state) {
        return ((T21BlockItemHook) item).universalcraft$updateCustomBlockEntityTag(pos, level, player, stack, state);
    }
}