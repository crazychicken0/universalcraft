package dev.universalcraft.shim;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;

/** tinkers18: an EntityDataSerializer as 1.20.1 mods write it, with 1.20.1's write and read. */
public interface T18DataSerializer<T> extends EntityDataSerializer<T> {
    void write(FriendlyByteBuf buf, T value);

    T read(FriendlyByteBuf buf);

    @Override
    default StreamCodec<RegistryFriendlyByteBuf, T> codec() {
        return StreamCodec.of((buf, value) -> write(buf, value), buf -> read(buf));
    }
}
