package dev.universalcraft.shim;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** The copy for 26.4, with the names a mod's members have after translation to 26.4. See the 1.21.10 copy. */
public abstract class ClientOldParticleType<T extends ParticleOptions> extends ParticleType<T> {
    private final ClientOldParticleDeserializer<T> deserializer;
    private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;

    protected ClientOldParticleType(boolean overrideLimiter, ClientOldParticleDeserializer<T> deserializer) {
        super(overrideLimiter);
        this.deserializer = deserializer;
        this.streamCodec = StreamCodec.of((buf, options) -> ((ClientOldParticleOptions) options).writeToNetwork(buf), buf -> deserializer.fromNetwork(this, buf));
    }

    /** getDeserializer() */
    public ClientOldParticleDeserializer<T> getDeserializer() {
        return deserializer;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }
}
