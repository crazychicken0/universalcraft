package dev.universalcraft.forge.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's ClientTickEvent, around each client tick. */
@Mixin(Minecraft.class)
abstract class ForgeClientTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$startTick(CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$endTick(CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
    }
}
