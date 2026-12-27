package dev.universalcraft.shim;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.network.syncher.EntityDataSerializer;

/** tinkers18: EntityDataSerializer.simple(writer, reader). */
public final class T18DataSerializers {
    private T18DataSerializers() {
    }

    public static <T> EntityDataSerializer<T> simple(StreamEncoder<RegistryFriendlyByteBuf, T> writer,
                                                     StreamDecoder<RegistryFriendlyByteBuf, T> reader) {
        return EntityDataSerializer.forValueType(StreamCodec.of(writer, reader));
    }
}
