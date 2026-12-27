package dev.universalcraft.client;

import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.api.ClientModInitializer;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Forge's client registration events that it posted while the game started, before client setup (listed before
 * ForgeClientBootstrap): entity model layers, then entity and block entity renderers.
 */
public final class ClientEventsBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ForgeMods.post(mod -> new EntityRenderersEvent.RegisterLayerDefinitions());
        ForgeMods.post(mod -> new EntityRenderersEvent.RegisterRenderers());
    }
}
