package net.minecraftforge.client.event;

import dev.universalcraft.shim.ClientSpriteRegistration;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Forge's particle provider registration, posted on each mod's bus while the client starts (Client27Bootstrap), as
 * Forge posted it right after the game made its particle engine, before client setup. Registrations go to Fabric API's
 * particle provider registry, which hands them to the engine; sprite set providers get the type's sprites from the
 * particle atlas, loaded from particles/[type id].json as before. Left out: registerSprite, whose provider type
 * changed beyond translation.
 */
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {
    public RegisterParticleProvidersEvent() {
    }

    /** A provider that needs no sprites of its own. */
    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type, ParticleProvider<T> provider) {
        ParticleFactoryRegistry.getInstance().register(type, provider);
    }

    /** A provider made from the type's sprite set. */
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type, ClientSpriteRegistration<T> registration) {
        ParticleFactoryRegistry.getInstance().register(type, sprites -> registration.create(sprites));
    }
}
