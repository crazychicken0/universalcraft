package dev.universalcraft.shim;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BlockColor, which 26.4 replaced by a list of tint sources per block (rule "class" in client26-26.rules). Level and
 * position are null when the colour is asked for without a world, as before.
 */
@FunctionalInterface
public interface ClientBlockColor {
    int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex);
}
