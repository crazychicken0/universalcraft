package dev.universalcraft.neo.mixin;

import dev.universalcraft.neo.NeoHooks;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void universalcraft$tickPre(BooleanSupplier hasTime, CallbackInfo info) {
        NeoHooks.post(ServerTickEvent.Pre.class, () -> new ServerTickEvent.Pre(hasTime, (MinecraftServer) (Object) this));
    }

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void universalcraft$tickPost(BooleanSupplier hasTime, CallbackInfo info) {
        NeoHooks.post(ServerTickEvent.Post.class, () -> new ServerTickEvent.Post(hasTime, (MinecraftServer) (Object) this));
    }
}
