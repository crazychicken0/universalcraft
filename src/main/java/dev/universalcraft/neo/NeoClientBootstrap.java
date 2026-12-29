package dev.universalcraft.neo;

import net.fabricmc.api.ClientModInitializer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup, after every mod's common setup. */
public final class NeoClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (NeoMods.converted().isEmpty()) return;
        NeoMods.post(mod -> new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent());
        registerParticles();
        NeoMods.post(FMLClientSetupEvent::new);
        NeoBootstrap.finish();
    }

    /** NeoForge's own event, when the carried library has it; its engine argument is only passed on to our shim. */
    private static void registerParticles() {
        try {
            var made = Class.forName("net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent").getConstructor(net.minecraft.client.particle.ParticleEngine.class);
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) made.newInstance((Object) null);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (ClassNotFoundException e) {
            // no mod asked for it
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
}
