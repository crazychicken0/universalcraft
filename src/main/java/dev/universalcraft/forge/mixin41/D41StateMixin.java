package dev.universalcraft.forge.mixin41;

import dev.universalcraft.forge.D41Soil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockState.isFertile, which asks the block. */
@Mixin(BlockState.class)
abstract class D41StateMixin implements D41Soil.FertileState {
    @Override
    public boolean isFertile(BlockGetter level, BlockPos pos) {
        BlockState self = (BlockState) (Object) this;
        return ((D41Soil.Fertile) self.getBlock()).isFertile(self, level, pos);
    }
}