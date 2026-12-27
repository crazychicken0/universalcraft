package dev.universalcraft.fluids26.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.fluids26.FluidPairs;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A liquid block beside the same liquid is not drawn between them; 1.20.1 asked isSame here. */
@Mixin(LiquidBlock.class)
abstract class FluidPairsBlockMixin {
    @WrapOperation(method = "skipRendering", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private boolean universalcraft$same(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }
}