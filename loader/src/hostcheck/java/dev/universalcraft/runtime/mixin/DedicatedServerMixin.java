package dev.universalcraft.runtime.mixin;

import dev.universalcraft.runtime.UcRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The runtime's own hook: after DedicatedServer.initServer() returns. */
@Mixin(targets = "net.minecraft.server.dedicated.DedicatedServer")
public abstract class DedicatedServerMixin {
    @Inject(method = "initServer", at = @At("RETURN"))
    private void uc$started(CallbackInfoReturnable<Boolean> cir) {
        UcRuntime.serverStarted(this);
    }
}
