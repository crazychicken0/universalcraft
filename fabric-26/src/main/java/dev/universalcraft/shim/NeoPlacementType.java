package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;

/** PlacementModifierType from 1.20.5 to 1.21.11, which only named a codec; the registry holds the codec itself since 26.1. */
@FunctionalInterface
public interface NeoPlacementType<P> {
    MapCodec<P> codec();
}
