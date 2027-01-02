package dev.universalcraft.neo.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/** NeoForge's AddReloadListenerEvent, added where the data load starts (see ForgeReloadMixin for Forge's). */
@Mixin(ReloadableServerResources.class)
abstract class ReloadableServerResourcesMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ReloadableServerResources;listeners()Ljava/util/List;"))
    private static List<PreparableReloadListener> universalcraft$addNeoReloadListeners(ReloadableServerResources resources,
            Operation<List<PreparableReloadListener>> original,
            @Local(argsOnly = true) ReloadableServerRegistries.LoadResult loaded) {
        List<PreparableReloadListener> listeners = new ArrayList<>(original.call(resources));
        for (Object listener : dev.universalcraft.neo.NeoDataEvents.reloadListeners(resources, loaded.layers().compositeAccess())) {
            listeners.add((PreparableReloadListener) listener);
        }
        return listeners;
    }
}
