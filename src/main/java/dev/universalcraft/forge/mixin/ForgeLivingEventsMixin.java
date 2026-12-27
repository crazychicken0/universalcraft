package dev.universalcraft.forge.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's LivingTickEvent (before the tick; cancelling skips it) and LivingJumpEvent (after the jump). */
@Mixin(LivingEntity.class)
abstract class ForgeLivingEventsMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void universalcraft$livingTick(CallbackInfo info) {
        if (MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingTickEvent((LivingEntity) (Object) this))) info.cancel();
    }

    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void universalcraft$jump(CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent((LivingEntity) (Object) this));
    }
}