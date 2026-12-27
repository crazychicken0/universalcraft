package dev.universalcraft.forge.mixin8;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's LivingKnockBackEvent at the start of a living entity's knockback: cancelling stops it, and the strength and
 * direction listeners settle on are the ones applied. 1.21.10 (a 26.4 copy has the same name).
 */
@Mixin(LivingEntity.class)
abstract class T8KnockbackMixin {
    @Unique private static final ThreadLocal<Boolean> universalcraft$posted = new ThreadLocal<>();

    @Shadow public abstract void knockback(double strength, double x, double z);

    @Inject(method = "knockback(DDD)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$knockBack(double strength, double x, double z, CallbackInfo ci) {
        if (universalcraft$posted.get() != null) return;
        LivingKnockBackEvent event = ForgeHooks.onLivingKnockBack((LivingEntity) (Object) this, (float) strength, x, z);
        if (event.isCanceled()) {
            ci.cancel();
            return;
        }
        if (event.getStrength() == (float) strength && event.getRatioX() == x && event.getRatioZ() == z) return;
        ci.cancel();
        universalcraft$posted.set(Boolean.TRUE);
        try {
            knockback(event.getStrength(), event.getRatioX(), event.getRatioZ());
        } finally {
            universalcraft$posted.remove();
        }
    }
}