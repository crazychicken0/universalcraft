package dev.universalcraft.neo;

import net.fabricmc.api.ClientModInitializer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup, after every mod's common setup. */
public final class NeoClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (NeoMods.converted().isEmpty()) return;
        NeoMods.post(mod -> new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent());
        NeoMods.post(FMLClientSetupEvent::new);
        NeoBootstrap.finish();
    }
}
