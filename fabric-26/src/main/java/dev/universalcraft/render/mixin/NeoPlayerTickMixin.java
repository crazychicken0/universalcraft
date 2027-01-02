package dev.universalcraft.render.mixin;

import dev.universalcraft.shim.NeoTicks;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's PlayerTickEvent, around each player's tick on either side. */
@Mixin(Player.class)
abstract class NeoPlayerTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$preTick(CallbackInfo ci) {
        NeoTicks.post("event.tick.PlayerTickEvent$Pre", this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$postTick(CallbackInfo ci) {
        NeoTicks.post("event.tick.PlayerTickEvent$Post", this);
    }
}