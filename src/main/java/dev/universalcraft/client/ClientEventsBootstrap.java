package dev.universalcraft.client;

import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraftforge.client.event.EntityRenderersEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Forge's client registration events that it posted while the game started, before client setup (listed before
 * ForgeClientBootstrap): entity model layers, then entity and block entity renderers.
 */
public final class ClientEventsBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> writeSmokeMarker());
        ForgeMods.post(mod -> new EntityRenderersEvent.RegisterLayerDefinitions());
        ForgeMods.post(mod -> new EntityRenderersEvent.RegisterRenderers());
    }

    private static void writeSmokeMarker() {
        Path request = Path.of(".universalcraft-client-smoke-request");
        if (!Files.exists(request)) return;
        try {
            Files.writeString(Path.of(".universalcraft-client-smoke-ready"), "CLIENT_STARTED\n");
        } catch (IOException e) {
            throw new RuntimeException("Could not write UniversalCraft client smoke marker", e);
        }
    }
}
