package dev.universalcraft.shim;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;

/**
 * ParticleEngine.SpriteParticleRegistration, gone since 1.21.9 (rule "class" in client27.rules): makes a particle
 * provider from the particle type's sprites. Forge mods hand it to RegisterParticleProvidersEvent.registerSpriteSet,
 * which gives it to Fabric API's particle provider registry.
 */
@FunctionalInterface
public interface ClientSpriteRegistration<T extends ParticleOptions> {
    ParticleProvider<T> create(SpriteSet sprites);
}
