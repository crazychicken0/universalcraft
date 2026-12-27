package net.minecraftforge.client.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Posted on each mod's bus once, before the client first loads its resources, as Forge posted it while the game
 * started (ClientReloadListenersMixin). Listeners join the client's resource manager after the game's own.
 */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {
    private final ReloadableResourceManager resourceManager;

    public RegisterClientReloadListenersEvent(ReloadableResourceManager resourceManager) {
        this.resourceManager = resourceManager;
    }

    public void registerReloadListener(PreparableReloadListener reloadListener) {
        resourceManager.registerReloadListener(dev.universalcraft.forge.S35GuardedListener.of(reloadListener));
    }
}
