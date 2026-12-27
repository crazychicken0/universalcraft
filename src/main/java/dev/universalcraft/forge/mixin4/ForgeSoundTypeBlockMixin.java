package dev.universalcraft.forge.mixin4;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's Block.getSoundType(state, level, pos, entity), with Forge's default, the block's own sound type, for mods
 * that call it. The game still asks the block's properties, so a mod's override of it is reported as a Forge-only
 * hook nobody calls.
 */
@Mixin(Block.class)
abstract class ForgeSoundTypeBlockMixin implements dev.universalcraft.forge.ForgeSoundAccess {
    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return state.getSoundType();
    }
}