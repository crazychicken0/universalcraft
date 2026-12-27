package dev.universalcraft.forge.mixin40;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** tinkers40: MovementInputUpdateEvent, just after the movement keys are read. */
@Mixin(LocalPlayer.class)
public abstract class T40InputMixin {
    @Shadow
    public ClientInput input;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
    private void universalcraft$inputRead(CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new MovementInputUpdateEvent((LocalPlayer) (Object) this, input));
    }
}
