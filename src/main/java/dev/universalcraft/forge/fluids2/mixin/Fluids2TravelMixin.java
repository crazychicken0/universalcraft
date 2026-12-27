package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1's LivingEntity.travel and jumping for Forge mod fluids, on 1.21.10 (26.4 has its own copy).
 *
 * <p>Travel: Forge moved an entity whose block position held a Forge mod type it was in as it moved it in water
 * (unless the type's {@code move} took over), ahead of lava. 1.21.10 moves by water when {@code isInWater()}, both in
 * travel's choice and in travelInFluid's, so both questions also answer yes for such an entity.
 *
 * <p>Jumping: Forge's aiStep measured the deepest type the entity was in; when that was a Forge mod type and the entity
 * was not standing in it shallowly, it swam up ({@code jumpInFluid}: +0.04 upward) instead of jumping from the ground.
 * The game knows only water and lava there, so for such an entity Forge's whole decision is taken here and the game's is
 * skipped (its {@code jumping} read answers false for that one check, and the jump delay it would reset is restored).
 */
@Mixin(LivingEntity.class)
abstract class Fluids2TravelMixin {
    @Shadow protected boolean jumping;
    @Shadow private int noJumpDelay;

    @Shadow protected abstract double getEffectiveGravity();
    @Shadow public abstract boolean isAffectedByFluids();
    @Shadow public abstract boolean canStandOnFluid(FluidState state);
    @Shadow public abstract void jumpFromGround();
    @Shadow protected abstract void jumpInLiquid(net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> tag);

    @Unique private boolean universalcraft$forgeJumped;
    @Unique private int universalcraft$jumpDelay;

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

    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z", ordinal = 0))
    private boolean universalcraft$travelChoice(LivingEntity self, Operation<Boolean> original) {
        return original.call(self) || ForgeEntityFluids.travelType(self) != null;
    }

    @WrapOperation(method = "travelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z", ordinal = 0))
    private boolean universalcraft$travelLikeWater(LivingEntity self, Operation<Boolean> original) {
        return original.call(self) || ForgeEntityFluids.travelType(self) != null;
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=jump"))
    private void universalcraft$forgeJump(CallbackInfo ci) {
        universalcraft$forgeJumped = false;
        LivingEntity self = (LivingEntity) (Object) this;
        if (!jumping || !isAffectedByFluids()) return;
        FluidType type = ForgeEntityFluids.maxHeightType(self);
        if (!ForgeFluids.isModType(type)) return;
        universalcraft$forgeJumped = true;
        double depth = ForgeEntityFluids.height(self, type);
        boolean inWater = self.isInWater() && depth > 0.0D;
        double threshold = self.getFluidJumpThreshold();
        boolean shallow = self.onGround() && !(depth > threshold);
        if (inWater && !shallow) {
            jumpInLiquid(FluidTags.WATER);
        } else if (self.isInLava() && !shallow) {
            jumpInLiquid(FluidTags.LAVA);
        } else if (!shallow) {
            // Forge's jumpInFluid(type): for a type other than lava, the entity's own jumpInLiquid as in water (Mob,
            // Bee and MagmaCube override both the same way); the base +0.04 upward at swim speed 1.
            jumpInLiquid(FluidTags.WATER);
        } else if ((self.onGround() || inWater && depth <= threshold) && noJumpDelay == 0) {
            jumpFromGround();
            noJumpDelay = 10;
        }
        universalcraft$jumpDelay = noJumpDelay;
    }

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;jumping:Z", opcode = org.objectweb.asm.Opcodes.GETFIELD, ordinal = 0))
    private boolean universalcraft$skipGameJump(boolean jumping) {
        return jumping && !universalcraft$forgeJumped;
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=travel"))
    private void universalcraft$keepJumpDelay(CallbackInfo ci) {
        if (universalcraft$forgeJumped) noJumpDelay = universalcraft$jumpDelay;
        universalcraft$forgeJumped = false;
    }
}
