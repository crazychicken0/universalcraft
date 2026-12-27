package dev.universalcraft.shim;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;

/**
 * tinkers18: an EntityDataSerializer as 1.20.1 mods write it. The old methods carry their intermediary names:
 * method_12715 is write, method_12716 read. 26.4 has its own copy (fabric-26).
 */
public interface T18DataSerializer<T> extends EntityDataSerializer<T> {
    void method_12715(FriendlyByteBuf buf, T value);

    T method_12716(FriendlyByteBuf buf);

    @Override
    default StreamCodec<RegistryFriendlyByteBuf, T> codec() {
        return StreamCodec.of((buf, value) -> method_12715(buf, value), buf -> method_12716(buf));
    }
}
