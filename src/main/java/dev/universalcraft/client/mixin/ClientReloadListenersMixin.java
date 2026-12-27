package dev.universalcraft.client.mixin;

import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge let mods add client reload listeners while the game started, before its first resource load
 * (RegisterClientReloadListenersEvent). That load is the client resource manager's first reload.
 */
@Mixin(ReloadableResourceManager.class)
abstract class ClientReloadListenersMixin {
    @Unique
    private static boolean universalcraft$forgeAdded;

    @Inject(method = "createReload", at = @At("HEAD"))
    private void universalcraft$addForgeListeners(CallbackInfoReturnable<?> info) {
        if (universalcraft$forgeAdded || Minecraft.getInstance() == null || Minecraft.getInstance().getResourceManager() != (Object) this) return;
        universalcraft$forgeAdded = true;
        ReloadableResourceManager self = (ReloadableResourceManager) (Object) this;
        ForgeMods.post(mod -> new RegisterClientReloadListenersEvent(self));
    }
}
