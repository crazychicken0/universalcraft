package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13ForgeAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * tinkers13 (26.4 copy: the water branch is travelInWater): where Forge 1.20.1 applied its own attributes to living entities (T13ForgeAttributes).
 * <ul>
 * <li>createLivingAttributes: every living entity has forge:swim_speed and forge:step_height_addition.</li>
 * <li>Swimming: the acceleration in water (moveRelative's amount, after depth strider / water movement efficiency and
 *     dolphin's grace) is multiplied by the swim speed; so are the pushes of swimming up (jumpInLiquid, water and lava)
 *     and down (goDownInWater), as Forge's jumpInFluid and sinkInFluid did. 1.21.10 swims in travelInFluid's first
 *     moveRelative, 26.4 in travelInWater's.</li>
 * <li>maxUpStep: plus the step height addition, never below 0 (Forge's getStepHeight).</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
abstract class T13LivingMixin {
    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void universalcraft$forgeAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        T13ForgeAttributes.addTo(cir.getReturnValue());
    }

    @ModifyArg(method = "travelInWater", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V", ordinal = 0), index = 0)
    private float universalcraft$swimAcceleration(float amount) {
        return amount * (float) T13ForgeAttributes.swimSpeed((LivingEntity) (Object) this);
    }

    @ModifyConstant(method = "jumpInLiquid", constant = @Constant(doubleValue = 0.03999999910593033))
    private double universalcraft$swimUp(double push) {
        return push * T13ForgeAttributes.swimSpeed((LivingEntity) (Object) this);
    }

    @ModifyConstant(method = "goDownInWater", constant = @Constant(doubleValue = -0.03999999910593033))
    private double universalcraft$swimDown(double push) {
        return push * T13ForgeAttributes.swimSpeed((LivingEntity) (Object) this);
    }

    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void universalcraft$stepHeight(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(T13ForgeAttributes.stepHeight((LivingEntity) (Object) this, cir.getReturnValueF()));
    }
}
