package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

/**
 * Particle types of before 1.20.5 (rules in client27.rules); loaded on both sides. A type's codec was a Codec and is a
 * MapCodec now, the fields of the particle beside its "type" field. Old codecs were built as record codecs, which are
 * map codecs wrapped as codecs; unwrapping gives the map codec back. Any other codec is read from the whole map.
 */
public final class ClientParticleTypes {
    private ClientParticleTypes() { }

    /** ParticleType.codec(): what an old type's override answered, as the map codec the game asks for. */
    public static <T> MapCodec<T> mapCodec(Codec<T> codec) {
        return MapCodec.assumeMapUnsafe(codec);
    }
}
