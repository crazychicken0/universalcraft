package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;

/** Rule-test fixture for the 26.4 target shim, which is compiled in the fabric-26 source set. */
public final class W26World {
    private W26World() {
    }

    public static <T> MapCodec<T> mapCodecValue(MapCodec<T> codec) {
        return codec;
    }
}
