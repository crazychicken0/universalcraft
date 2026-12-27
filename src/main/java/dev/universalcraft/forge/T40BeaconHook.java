package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers40: Forge's Block.getBeaconColorMultiplier, added to every block (T40BlockMixin). */
public interface T40BeaconHook {
    float[] universalcraft$getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon);
}
