package dev.universalcraft.client.mixin;

import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Forge let mods add client reload listeners while the game started, before its first resource load
 * (RegisterClientReloadListenersEvent). That load is the client resource manager's first reload.
 */
@Mixin(ReloadableResourceManager.class)
abstract class ClientReloadListenersMixin {
    @Unique
    private static boolean universalcraft$forgeAdded;

    @Shadow
    @Final
    private List<PreparableReloadListener> listeners;

    @Inject(method = "createReload", at = @At("HEAD"))
    private void universalcraft$addForgeListeners(CallbackInfoReturnable<?> info) {
        if (universalcraft$forgeAdded || Minecraft.getInstance() == null || Minecraft.getInstance().getResourceManager() != (Object) this) return;
        universalcraft$forgeAdded = true;
        ReloadableResourceManager self = (ReloadableResourceManager) (Object) this;
        ForgeMods.post(mod -> new RegisterClientReloadListenersEvent(self));
        int before = listeners.size();
        dev.universalcraft.neo.NeoDataEvents.clientReloadListeners(self);
        // A NeoForge mod's reader that fails must not fail the whole load.
        for (int i = before; i < listeners.size(); i++) listeners.set(i, dev.universalcraft.forge.S35GuardedListener.of(listeners.get(i)));
    }
}
