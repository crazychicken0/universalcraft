package dev.universalcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Every block. */
public interface OldBlock {
    void universalcraft$onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved);
}
