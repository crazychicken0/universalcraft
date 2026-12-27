package dev.universalcraft.neo.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ReloadableResourceManager.class)
abstract class ReloadableResourceManagerMixin {
    @Unique
    private static boolean universalcraft$added;

    @Shadow
    public abstract void registerReloadListener(PreparableReloadListener listener);

    /** The first reload of the client's resources is where NeoForge lets mods add their listeners. */
    @Inject(method = "createReload", at = @At("HEAD"))
    private void universalcraft$addListeners(CallbackInfoReturnable<?> info) {
        if (universalcraft$added || Minecraft.getInstance() == null || Minecraft.getInstance().getResourceManager() != (Object) this) return;
        universalcraft$added = true;
        AddClientReloadListenersEvent event = new AddClientReloadListenersEvent();
        ModLoader.postEvent(event);
        event.sorted().forEach(l -> registerReloadListener(dev.universalcraft.forge.S35GuardedListener.of(l)));
    }
}
