package dev.universalcraft.forge.mixin10;

import dev.universalcraft.forge.T10Living;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's ServerPlayer patch: LivingDeathEvent right after the death game event (cancelling stops the rest of die);
 * PlayerChangedDimensionEvent once the player is in the new level (the end of triggerDimensionChangeTriggers, which
 * teleport calls just before the place Forge posts it).
 */
@Mixin(ServerPlayer.class)
abstract class T10ServerPlayerMixin {
    @Inject(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;gameEvent(Lnet/minecraft/core/Holder;)V",
            ordinal = 0, shift = At.Shift.AFTER), cancellable = true)
    private void universalcraft$death(DamageSource source, CallbackInfo ci) {
        if (T10Living.onLivingDeath((ServerPlayer) (Object) this, source)) ci.cancel();
    }

    @Inject(method = "triggerDimensionChangeTriggers", at = @At("TAIL"))
    private void universalcraft$changedDimension(ServerLevel from, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(self, from.dimension(), self.level().dimension()));
    }
}