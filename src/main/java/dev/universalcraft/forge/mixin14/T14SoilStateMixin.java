package dev.universalcraft.forge.mixin14;

import dev.universalcraft.forge.T14Plants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockState.canSustainPlant, which asks the block. */
@Mixin(BlockState.class)
abstract class T14SoilStateMixin implements T14Plants.SoilState {
    @Override
    public boolean canSustainPlant(BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        BlockState self = (BlockState) (Object) this;
        return ((T14Plants.Soil) self.getBlock()).canSustainPlant(self, level, pos, facing, plantable);
    }
}
