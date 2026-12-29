package dev.universalcraft.shim;

import com.mojang.serialization.Codec;

/** util.random.Weight of 1.21.1, which the game has since made a plain int. */
public record NeoWeight(int value) {
    public static final Codec<NeoWeight> CODEC = Codec.INT.xmap(NeoWeight::of, NeoWeight::value);

    public static NeoWeight of(int value) {
        return new NeoWeight(value);
    }

    public int asInt() {
        return value;
    }
}
