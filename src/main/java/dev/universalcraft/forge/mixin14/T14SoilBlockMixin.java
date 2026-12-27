package dev.universalcraft.forge.mixin14;

import dev.universalcraft.forge.T14Plants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Block.canSustainPlant with Forge's default; converted mods' soil blocks override it. */
@Mixin(Block.class)
abstract class T14SoilBlockMixin implements T14Plants.Soil {
    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        return T14Plants.defaultSustains((Block) (Object) this, state, level, pos, facing, plantable);
    }
}
