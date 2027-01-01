package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * NeoForge 1.21.1 mods wrote BlockColor against the broader BlockAndLightGetter (neo1211-26.rules), while Forge 1.20.1
 * mods kept the tint getter type ({@link ClientBlockColor}). A lambda implements exactly the functional interface method
 * it was compiled against, so the two need their own interface with the matching parameter type.
 */
@FunctionalInterface
public interface N21BlockColor {
    int getColor(BlockState state, BlockAndLightGetter level, BlockPos pos, int tintIndex);
}
