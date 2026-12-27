package dev.universalcraft.client27;

import dev.universalcraft.forge.ForgeMods;
import dev.universalcraft.shim.ClientArmorLayers;
import net.fabricmc.api.ClientModInitializer;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * Forge's client registration events that it posted while the game started, before client setup (listed after
 * ClientEventsBootstrap and before ForgeClientBootstrap): particle providers, posted by Forge right after the game made
 * its particle engine. Fabric API keeps the providers until the engine is made. Also registers the model layers of
 * before 1.21.9 that the game no longer has (ClientArmorLayers).
 */
public final class Client27Bootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientArmorLayers.register();
        ForgeMods.post(mod -> new RegisterParticleProvidersEvent());
    }
}
