package dev.universalcraft.world.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** onRemove of before 1.21.5; overridden by old blocks. */
@Mixin(BlockBehaviour.class)
abstract class BlockBehaviourMixin implements dev.universalcraft.world.OldBlock {
    @Override
    public void universalcraft$onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
    }
}
