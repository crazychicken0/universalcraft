package dev.universalcraft.forge.mixin6;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's AddReloadListenerEvent: in ReloadableServerResources.loadResources, where the reload is started with the
 * game's listeners, Forge added those of the event after them. The method here is the lambda that starts it, chosen
 * by what it calls, as its name differs between versions.
 */
@Mixin(ReloadableServerResources.class)
abstract class ForgeReloadMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ReloadableServerResources;listeners()Ljava/util/List;"))
    private static List<PreparableReloadListener> universalcraft$addReloadListeners(ReloadableServerResources resources,
                                                                                     Operation<List<PreparableReloadListener>> original,
                                                                                     @Local(argsOnly = true) ReloadableServerRegistries.LoadResult loaded) {
        List<PreparableReloadListener> listeners = new ArrayList<>(original.call(resources));
        HolderLookup.Provider lookup = loaded.lookupWithUpdatedTags();
        dev.universalcraft.forge.ForgeLoot.loadingLookup(lookup);
        ICondition.IContext context = dev.universalcraft.forge.ForgeConditionHooks.reloadContext(lookup);
        listeners.addAll(ForgeEventFactory.onResourceReload(resources, loaded.layers().compositeAccess(), context));
        return listeners;
    }
}
