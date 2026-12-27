package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's breathing rule (ForgeHooks.onLivingBreathe) for eyes in a Forge mod fluid. The game's baseTick handles water:
 * eyes in water and no bubble column use up air unless the entity can breathe there, then drown; anything else refills
 * air. Forge did the same for every type, asking the type instead of canBreatheUnderwater, and let a rider stay unless
 * the type said otherwise. So for eyes in a Forge mod type the water branch runs with Forge's two answers; water,
 * lava, air and other mods' fluids are untouched.
 */
@Mixin(LivingEntity.class)
abstract class Fluids2BreatheMixin {
    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean universalcraft$eyesInForgeFluid(LivingEntity self, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(self, tag) || ForgeEntityFluids.eyeModType(self) != null;
    }

    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;canBreatheUnderwater()Z"))
    private boolean universalcraft$breathesInForgeFluid(LivingEntity self, Operation<Boolean> original) {
        FluidType type = ForgeEntityFluids.eyeModType(self);
        return type == null ? original.call(self) : !type.canDrownIn(self);
    }

    /**
     * Since 1.21 the game refills air of an entity that breathes with its eyes in water (the first refill in baseTick,
     * on both targets). Forge 1.20.1 refilled only with the eyes in air (or a bubble column), so in a Forge mod type
     * an entity that does not drown keeps its air as it is.
     */
    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;increaseAirSupply(I)I"))
    private int universalcraft$noRefillInForgeFluid(LivingEntity self, int air, Operation<Integer> original) {
        return ForgeEntityFluids.eyeModType(self) != null ? air : original.call(self, air);
    }

    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;dismountsUnderwater()Z"))
    private boolean universalcraft$dismountsInForgeFluid(Entity vehicle, Operation<Boolean> original) {
        FluidType type = ForgeEntityFluids.eyeModType((LivingEntity) (Object) this);
        return type == null ? original.call(vehicle) : !type.canRideVehicleUnder(vehicle, (LivingEntity) (Object) this);
    }
}
