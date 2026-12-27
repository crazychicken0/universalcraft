package dev.universalcraft.shim;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * ParticleType as it was before 1.20.5, for mod classes that extended it (rule "extend" in client27.rules); loaded on
 * both sides. The old type was made with a deserializer, which read options sent over the network (fromNetwork), and the
 * options wrote themselves (writeToNetwork); the new type names a stream codec instead, which is made of those two.
 * The codec's change (Codec to MapCodec) is an adapt rule. Methods carry the intermediary names old mods call them by on
 * 1.21.10; the 26.4 copy has Mojang's.
 */
public abstract class ClientOldParticleType<T extends ParticleOptions> extends ParticleType<T> {
    private final ClientOldParticleDeserializer<T> deserializer;
    private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;

    protected ClientOldParticleType(boolean overrideLimiter, ClientOldParticleDeserializer<T> deserializer) {
        super(overrideLimiter);
        this.deserializer = deserializer;
        this.streamCodec = StreamCodec.of((buf, options) -> ((ClientOldParticleOptions) options).method_10294(buf), buf -> deserializer.method_10297(this, buf));
    }

    /** getDeserializer() */
    public ClientOldParticleDeserializer<T> method_10298() {
        return deserializer;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }
}
