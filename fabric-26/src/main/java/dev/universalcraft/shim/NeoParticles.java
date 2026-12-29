package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;

/** ParticleEngine's registration methods that NeoForge's particle event calls, through Fabric's registry. */
public final class NeoParticles {
    private NeoParticles() { }

    public static <T extends ParticleOptions> void special(ParticleEngine engine, ParticleType<T> type, ParticleProvider<T> provider) {
        ParticleProviderRegistry.getInstance().register(type, provider::createParticle); // the game refuses one object for two types
    }

    public static <T extends ParticleOptions> void sprite(ParticleEngine engine, ParticleType<T> type, ParticleProvider.Sprite<T> provider) {
        ParticleProviderRegistry.getInstance().register(type, sprites -> (options, level, x, y, z, dx, dy, dz, random) -> {
            SingleQuadParticle particle = provider.createParticle(options, level, x, y, z, dx, dy, dz, random);
            if (particle != null) particle.setSpriteFromAge(sprites);
            return particle;
        });
    }

    public static <T extends ParticleOptions> void spriteSet(ParticleEngine engine, ParticleType<T> type, ClientSpriteRegistration<T> registration) {
        ParticleProviderRegistry.getInstance().register(type, sprites -> registration.create(sprites)::createParticle);
    }
}
