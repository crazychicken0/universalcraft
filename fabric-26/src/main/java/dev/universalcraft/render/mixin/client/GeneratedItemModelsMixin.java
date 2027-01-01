package dev.universalcraft.render.mixin.client;

import dev.universalcraft.models.GeneratedItemModels;
import dev.universalcraft.neo.NeoMods;
import net.minecraft.client.resources.model.ClientItemInfoLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** A runtime pack can add old-format item models after jar conversion. */
@Mixin(ClientItemInfoLoader.class)
abstract class GeneratedItemModelsMixin {
    @Inject(method = "scheduleLoad", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$generatedModels(ResourceManager resources, Executor executor,
            CallbackInfoReturnable<CompletableFuture<ClientItemInfoLoader.LoadedClientInfos>> cir) {
        var namespaces = new HashSet<String>();
        for (var mod : NeoMods.converted()) mod.getModInfos().forEach(info -> namespaces.add(info.getModId()));
        if (namespaces.isEmpty()) return;
        cir.setReturnValue(cir.getReturnValue().thenApply(loaded -> GeneratedItemModels.complete(loaded,
                BuiltInRegistries.ITEM.keySet(), namespaces, path -> resources.getResource(path).isPresent())));
    }
}
