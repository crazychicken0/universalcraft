package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

/** A PlacementModifierType of 1.20.1 named a Codec; the game wants a MapCodec now (adapt rule in delight45.rules). */
public final class C27PlacementType {
    private C27PlacementType() {
    }

    public static MapCodec<?> mapCodec(Codec<?> codec) {
        return codec instanceof MapCodec.MapCodecCodec<?> map ? map.codec() : codec.fieldOf("value");
    }
}