package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.Collection;

/**
 * tinkers25: the methods Forge 1.20.1 added to FriendlyByteBuf. Writer and reader are both ours, so the bytes need only
 * match each other: an entry is written as its registry name, not Forge's numeric id.
 */
public final class T25Bufs {
    private T25Bufs() { }

    public static void writeFluidStack(FriendlyByteBuf buf, FluidStack stack) {
        stack.writeToPacket(buf);
    }

    public static FluidStack readFluidStack(FriendlyByteBuf buf) {
        return FluidStack.readFromPacket(buf);
    }

    public static <V> void writeRegistryIdUnsafe(FriendlyByteBuf buf, IForgeRegistry<V> registry, Object entry) {
        @SuppressWarnings("unchecked") V value = (V) entry;
        ResourceLocation key = registry.getKey(value);
        if (key == null) throw new IllegalArgumentException(entry + " is not in " + registry.getRegistryName());
        buf.writeResourceLocation(key);
    }

    public static <V> void writeRegistryIdByName(FriendlyByteBuf buf, IForgeRegistry<V> registry, ResourceLocation key) {
        if (registry.getValue(key) == null) throw new IllegalArgumentException(key + " is not in " + registry.getRegistryName());
        buf.writeResourceLocation(key);
    }

    public static <V> Object readRegistryIdUnsafe(FriendlyByteBuf buf, IForgeRegistry<V> registry) {
        return registry.getValue(buf.readResourceLocation());
    }

    /** 1.20.1's writeWithCodec: the value as NBT. The game's own returns the buffer now and reads with a size limit. */
    public static <T> void writeWithCodec(FriendlyByteBuf buf, DynamicOps<Tag> ops, Codec<T> codec, Object value) {
        @SuppressWarnings("unchecked") T typed = (T) value;
        buf.writeNbt(codec.encodeStart(ops, typed).getOrThrow(message -> new EncoderException("Failed to encode: " + message)));
    }

    public static <T> Object readWithCodec(FriendlyByteBuf buf, DynamicOps<Tag> ops, Codec<T> codec) {
        Tag tag = buf.readNbt(NbtAccounter.unlimitedHeap());
        return codec.parse(ops, tag).getOrThrow(message -> new DecoderException("Failed to decode: " + message));
    }

    public static <T> void writeCollection(FriendlyByteBuf buf, Collection<T> values, StreamEncoder<? super FriendlyByteBuf, T> writer) {
        buf.writeVarInt(values.size());
        for (T value : values) writer.encode(buf, value);
    }

    /** limitedTag: Forge sent only the share tag when false; the game's stack codec sends all of the stack. */
    public static FriendlyByteBuf writeItemStack(FriendlyByteBuf buf, ItemStack stack, boolean limitedTag) {
        return WorldStacks.writeItem(buf, stack);
    }
}
