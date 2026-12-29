package dev.universalcraft.mixin.neo26;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mods' own levers ask the game's lever for its shape with their own state, which worked while the shape only read the
 * face and the facing. The shape is now looked up by a lever's state, so theirs is turned into one.
 */
@Mixin(LeverBlock.class)
public abstract class LeverShapeMixin {
    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void universalcraft$foreign(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context,
            CallbackInfoReturnable<VoxelShape> info) {
        if (state.getBlock() instanceof LeverBlock) return;
        BlockState lever = Blocks.LEVER.defaultBlockState();
        if (!state.hasProperty(LeverBlock.FACE) || !state.hasProperty(LeverBlock.FACING)) return;
        lever = lever.setValue(LeverBlock.FACE, state.getValue(LeverBlock.FACE)).setValue(LeverBlock.FACING, state.getValue(LeverBlock.FACING));
        info.setReturnValue(lever.getShape(level, pos, context));
    }
}
