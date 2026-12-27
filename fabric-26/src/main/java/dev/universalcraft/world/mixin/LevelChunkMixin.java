package dev.universalcraft.world.mixin;

import dev.universalcraft.world.OldBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Tells old blocks that they are being replaced, while their block entity is still there. The 26.4 version: the
 * "is it still the same block" test that the hook sits before became {@code BlockState.is(Object)}.
 */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @Shadow @Final Level level;

    @ModifyVariable(method = "setBlockState", ordinal = 1, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
    private BlockState universalcraft$onRemove(BlockState old, BlockPos pos, BlockState now, int flags) {
        if (!level.isClientSide()) ((OldBlock) old.getBlock()).universalcraft$onRemove(old, level, pos, now, (flags & 64) != 0);
        return old;
    }
}
