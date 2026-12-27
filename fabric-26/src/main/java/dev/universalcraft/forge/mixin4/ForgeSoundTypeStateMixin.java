package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldSoundType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockState.getSoundType(level, pos, entity), which asks the block. The copy for 26.4, where sound types are BlockSoundSets. */
@Mixin(BlockState.class)
abstract class ForgeSoundTypeStateMixin {
    public OldSoundType getSoundType(LevelReader level, BlockPos pos, @Nullable Entity entity) {
        BlockState self = (BlockState) (Object) this;
        return ((dev.universalcraft.forge.ForgeSoundAccess) self.getBlock()).getSoundType(self, level, pos, entity);
    }
}