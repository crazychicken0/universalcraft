package dev.universalcraft.fluids26.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.fluids26.FluidPairs;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FlowingFluid's own fluid comparisons: 1.20.1 asked isSame in each of these places (neighbouring sources, flow, solid
 * faces, holes, the fluid above), so a Forge fluid's source and flowing objects spread and level as one fluid.
 */
@Mixin(FlowingFluid.class)
abstract class FluidPairsFlowingMixin {
    @WrapOperation(method = {"affectsFlow", "isSolidFace", "getNewLiquid", "isWaterHole", "isSourceBlockOfThisType"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private boolean universalcraft$same(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }

    @WrapOperation(method = "hasSameAbove",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private static boolean universalcraft$sameAbove(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }
}
