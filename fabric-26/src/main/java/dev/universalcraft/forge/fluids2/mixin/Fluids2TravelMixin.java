package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1's LivingEntity.travel for Forge mod fluids, on 26.4 (the 1.21.10 copy also does jumping).
 *
 * <p>Forge moved an entity whose block position held a Forge mod type it was in as it moved it in water (unless the
 * type's {@code move} took over), ahead of lava, and in air when it touched such a fluid only elsewhere. 26.4 tracks
 * every fluid the box touches and moves by fluid whenever there is any ({@code isInLiquid}), by water when
 * {@code isInWater()}, otherwise as in lava. So: travel by fluid only for water, lava, another mod's fluid, or a Forge
 * mod type at the block position; and by water for the last too.
 *
 * <p>Jumping needs nothing: 26.4 swims up (+0.04) in any fluid deeper than the jump threshold, as Forge's jumpInFluid
 * did for the deepest type.
 */
@Mixin(LivingEntity.class)
abstract class Fluids2TravelMixin {
    @Shadow protected abstract double getEffectiveGravity();
    @Shadow public abstract boolean isAffectedByFluids();
    @Shadow public abstract boolean canStandOnFluid(FluidState state);

    /** Forge's FluidType.move: a type that moves the entity itself replaces the game's movement. */
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void universalcraft$typeMoves(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isInWater()) return;
        FluidType type = ForgeEntityFluids.travelType(self);
        if (type == null) return;
        FluidState state = self.level().getFluidState(self.blockPosition());
        if (isAffectedByFluids() && !canStandOnFluid(state) && type.move(state, self, input, getEffectiveGravity())) ci.cancel();
    }

    @WrapOperation(method = "shouldTravelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInLiquid()Z"))
    private boolean universalcraft$travelChoice(LivingEntity self, Operation<Boolean> original) {
        if (!original.call(self)) return false;
        return self.isInWater() || self.isInLava() || ForgeEntityFluids.travelType(self) != null || ForgeEntityFluids.inOtherFluid(self);
    }

    @WrapOperation(method = "travelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z", ordinal = 0))
    private boolean universalcraft$travelLikeWater(LivingEntity self, Operation<Boolean> original) {
        return original.call(self) || ForgeEntityFluids.travelType(self) != null;
    }
}
