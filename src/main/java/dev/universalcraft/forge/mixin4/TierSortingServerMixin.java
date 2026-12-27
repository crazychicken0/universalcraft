package dev.universalcraft.forge.mixin4;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.TierSortingRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

/**
 * Forge sorts tiers in a reload listener of the server's data. Here that happens when the server starts with the
 * data it loaded, and after each /reload once the new data is in place.
 */
@Mixin(MinecraftServer.class)
abstract class TierSortingServerMixin {
    @Inject(method = "runServer", at = @At("HEAD"))
    private void universalcraft$sortTiers(CallbackInfo info) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        TierSortingRegistry.reload(server, server.getResourceManager());
    }

    @Inject(method = "reloadResources", at = @At("RETURN"))
    private void universalcraft$sortTiersAgain(Collection<String> packs, CallbackInfoReturnable<CompletableFuture<Void>> info) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        info.getReturnValue().thenRun(() -> TierSortingRegistry.reload(server, server.getResourceManager()));
    }
}
