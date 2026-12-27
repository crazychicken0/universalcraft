package dev.universalcraft.forge.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Forge's ServerTickEvent, around the whole server tick as in Forge. */
@Mixin(MinecraftServer.class)
abstract class ForgeServerTickMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void universalcraft$startTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.START, haveTime, (MinecraftServer) (Object) this));
    }

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void universalcraft$endTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.END, haveTime, (MinecraftServer) (Object) this));
    }
}
