package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.resources.ResourceKey;

/**
 * biomes26: RegistryFileCodec.create(key, codec), which 26.4 dropped (only the form with allowInline is left, and it
 * returns a plain Codec). The fabric-26 copy of this class is the 26.4 one; mods' calls are sent there by
 * biomes26-26.rules.
 */
public final class B26Codecs {
    private B26Codecs() { }

    public static <E> RegistryFileCodec<E> create(ResourceKey<? extends Registry<E>> key, Codec<E> codec) {
        return RegistryFileCodec.create(key, codec);
    }
}
