package net.minecraftforge.client.event;

import dev.universalcraft.shim.ClientSpriteRegistration;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * The 26.4 form of the shared class: Fabric API renamed its ParticleFactoryRegistry to ParticleProviderRegistry.
 * Left out: registerSprite, whose provider type changed beyond translation.
 */
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {
    public RegisterParticleProvidersEvent() {
    }

    /** A provider that needs no sprites of its own. */
    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type, ParticleProvider<T> provider) {
        ParticleProviderRegistry.getInstance().register(type, provider);
    }

    /** A provider made from the type's sprite set. */
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type, ClientSpriteRegistration<T> registration) {
        ParticleProviderRegistry.getInstance().register(type, sprites -> registration.create(sprites));
    }
}
