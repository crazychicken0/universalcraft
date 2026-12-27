package dev.universalcraft.fluids26.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.fluids26.FluidPairs;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fluid renderer joins faces and heights of the same fluid; 1.20.1 asked isSame here (client only). */
@Mixin(FluidRenderer.class)
abstract class FluidPairsRendererMixin {
    @WrapOperation(method = "isNeighborSameFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private static boolean universalcraft$same(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }

    @WrapOperation(method = "getHeight(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)F",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private boolean universalcraft$sameHeight(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }
}