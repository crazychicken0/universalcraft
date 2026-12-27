package dev.universalcraft.render.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;

/**
 * NeoForge's BlockState.getLightEmission(BlockGetter, BlockPos). NeoForge answers with the block's own answer, which
 * by default is extra light from the chunk's auxiliary light manager (none here, see NeoBlockGetter) or else the
 * state's light emission. Blocks overriding NeoForge's per-position hook are refused by the converter.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateLightMixin {
    public int getLightEmission(BlockGetter level, BlockPos pos) {
        return ((BlockBehaviour.BlockStateBase) (Object) this).getLightEmission();
    }
}