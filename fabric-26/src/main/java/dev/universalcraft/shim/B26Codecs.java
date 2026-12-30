package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.codec.RegistryFileCodec;
import net.minecraft.resources.ResourceKey;

/**
 * biomes26: RegistryFileCodec.create(key, codec) of 1.21.10, gone on 26.4. The old form allowed inline values, so this
 * is create(key, codec, true); that returns a plain Codec on 26.4 but it is always a RegistryFileCodec.
 */
public final class B26Codecs {
    private B26Codecs() { }

    public static <E> RegistryFileCodec<E> create(ResourceKey<? extends Registry<E>> key, Codec<E> codec) {
        return (RegistryFileCodec<E>) RegistryFileCodec.create(key, codec, true);
    }

    /** Keeps the 1.21.1 overload's inline policy when adapting it to 26.4. */
    public static <E> RegistryFileCodec<E> createWithInline(ResourceKey<? extends Registry<E>> key, Codec<E> codec, boolean allowInline) {
        return (RegistryFileCodec<E>) RegistryFileCodec.create(key, codec, allowInline);
    }
}
