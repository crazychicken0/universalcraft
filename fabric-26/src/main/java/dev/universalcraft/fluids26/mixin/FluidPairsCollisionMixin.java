package dev.universalcraft.fluids26.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.fluids26.FluidPairs;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Standing on a fluid not below the same fluid; 1.20.1 asked isSame here. */
@Mixin(EntityCollisionContext.class)
abstract class FluidPairsCollisionMixin {
    @WrapOperation(method = "canStandOnFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Ljava/lang/Object;)Z"))
    private boolean universalcraft$same(FluidState state, Object other, Operation<Boolean> original) {
        return FluidPairs.same(state, other, original);
    }
}