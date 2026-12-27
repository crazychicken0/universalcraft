package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeMods;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;

/** Loads the server configs of converted Forge mods with the world they belong to. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Shadow
    public abstract Path getWorldPath(LevelResource resource);

    @Inject(method = "runServer", at = @At("HEAD"))
    private void universalcraft$starting(CallbackInfo info) {
        ForgeMods.worldStarting(getWorldPath(LevelResource.ROOT));
        net.neoforged.neoforge.server.ServerLifecycleHooks.setCurrentServer((MinecraftServer) (Object) this);
        dev.universalcraft.neo.NeoConfigs.worldStarting(getWorldPath(LevelResource.ROOT));
    }

    @Inject(method = "stopServer", at = @At("TAIL"))
    private void universalcraft$stopped(CallbackInfo info) {
        ForgeMods.worldStopped();
        dev.universalcraft.neo.NeoConfigs.worldStopped();
        net.neoforged.neoforge.server.ServerLifecycleHooks.setCurrentServer(null);
    }
}
