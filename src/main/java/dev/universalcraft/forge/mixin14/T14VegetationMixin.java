package dev.universalcraft.forge.mixin14;

import dev.universalcraft.forge.T14Plants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's BushBlock (the game's VegetationBlock) is a plant (IPlantable), and asks the soil below whether it survives
 * there: canSurvive is Forge's where a converted mod's soil or plant is involved (T14Plants.forgeDecides).
 */
@Mixin(VegetationBlock.class)
abstract class T14VegetationMixin implements IPlantable, T14Plants.Plant {
    @Shadow
    protected abstract boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos);

    @Override
    public BlockState getPlant(BlockGetter level, BlockPos pos) {
        return IPlantable.plantOf((VegetationBlock) (Object) this, level, pos);
    }

    @Override
    public boolean universalcraft$mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
        return mayPlaceOn(soil, level, pos);
    }

    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgeSoil(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        VegetationBlock self = (VegetationBlock) (Object) this;
        // Forge asked the soil only for the plant's own state; other states (a placement test) took mayPlaceOn.
        if (state.getBlock() != self || !T14Plants.forgeDecides(self, level.getBlockState(pos.below()))) return;
        cir.setReturnValue(T14Plants.canSurvive(self, level, pos));
    }
}
