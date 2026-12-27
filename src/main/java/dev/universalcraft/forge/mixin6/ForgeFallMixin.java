package dev.universalcraft.forge.mixin6;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's LivingFallEvent, at the start of LivingEntity.causeFallDamage: cancelled, no fall damage is dealt (and the
 * method answers false); otherwise the fall goes on with the event's distance and multiplier.
 */
@Mixin(LivingEntity.class)
abstract class ForgeFallMixin {
    @WrapMethod(method = "causeFallDamage")
    private boolean universalcraft$livingFall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        float[] fall = ForgeHooks.onLivingFall((LivingEntity) (Object) this, (float) distance, multiplier);
        if (fall == null) return false;
        double newDistance = fall[0] == (float) distance ? distance : fall[0];
        return original.call(newDistance, fall[1], source);
    }
}
