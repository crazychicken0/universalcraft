package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

/** PlacementModifierType of 1.20.1, which only named a codec; the registry holds the MapCodec itself since 26.1. */
@FunctionalInterface
public interface C27PlacementType<P> {
    Codec<P> codec();

    static MapCodec<?> toGame(C27PlacementType<?> type) {
        Codec<?> codec = type.codec();
        return codec instanceof MapCodec.MapCodecCodec<?> map ? map.codec() : codec.fieldOf("value");
    }
}