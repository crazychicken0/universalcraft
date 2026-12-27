package dev.universalcraft.forge;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Forge's Block.getSoundType with the place and the entity, which a mixin adds to blocks. fabric-26 has its own copy. */
public interface ForgeSoundAccess {
    SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity);
}