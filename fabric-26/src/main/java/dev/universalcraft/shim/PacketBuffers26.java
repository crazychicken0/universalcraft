package dev.universalcraft.shim;

import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/** Removed packet helpers. Pass the original buffer through to codecs that need its registry access. */
public final class PacketBuffers26 {
    private PacketBuffers26() { }

    private static int count(FriendlyByteBuf buffer) {
        int count = ByteBufCodecs.readCount(buffer, CompressionDecoder.MAXIMUM_UNCOMPRESSED_LENGTH);
        if (count < 0) throw new DecoderException("Negative collection size " + count);
        return count;
    }

    public static <B extends FriendlyByteBuf, T, C extends Collection<T>> C readCollection(
            B buffer, IntFunction<C> factory, StreamDecoder<? super B, T> reader) {
        int count = count(buffer);
        C values = factory.apply(count);
        for (int i = 0; i < count; i++) values.add(reader.decode(buffer));
        return values;
    }

    public static <B extends FriendlyByteBuf, T> List<T> readList(B buffer, StreamDecoder<? super B, T> reader) {
        return readCollection(buffer, n -> new ArrayList<>(Math.min(n, ByteBufCodecs.MAX_INITIAL_COLLECTION_SIZE)), reader);
    }

    public static <B extends FriendlyByteBuf, K, V, M extends Map<K, V>> M readMapWithFactory(
            B buffer, IntFunction<M> factory, StreamDecoder<? super B, K> keys, StreamDecoder<? super B, V> values) {
        int count = count(buffer);
        M map = factory.apply(count);
        for (int i = 0; i < count; i++) map.put(keys.decode(buffer), values.decode(buffer));
        return map;
    }

    public static <B extends FriendlyByteBuf, K, V> Map<K, V> readMap(
            B buffer, StreamDecoder<? super B, K> keys, StreamDecoder<? super B, V> values) {
        return readMapWithFactory(buffer, n -> HashMap.newHashMap(Math.min(n, ByteBufCodecs.MAX_INITIAL_COLLECTION_SIZE)), keys, values);
    }

    public static <B extends FriendlyByteBuf, K, V> void writeMap(
            B buffer, Map<K, V> map, StreamEncoder<? super B, K> keys, StreamEncoder<? super B, V> values) {
        buffer.writeVarInt(map.size());
        map.forEach((key, value) -> {
            keys.encode(buffer, key);
            values.encode(buffer, value);
        });
    }

    public static IntList readIntIdList(FriendlyByteBuf buffer) {
        int count = count(buffer);
        var ids = new IntArrayList(Math.min(count, ByteBufCodecs.MAX_INITIAL_COLLECTION_SIZE));
        for (int i = 0; i < count; i++) ids.add(buffer.readVarInt());
        return ids;
    }

    public static void writeIntIdList(FriendlyByteBuf buffer, IntList ids) {
        buffer.writeVarInt(ids.size());
        for (var it = ids.iterator(); it.hasNext();) buffer.writeVarInt(it.nextInt());
    }

    public static Vec3 readVec3(FriendlyByteBuf buffer) {
        return Vec3.STREAM_CODEC.decode(buffer);
    }

    public static void writeVec3(FriendlyByteBuf buffer, Vec3 value) {
        Vec3.STREAM_CODEC.encode(buffer, value);
    }
}
