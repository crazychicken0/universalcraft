package dev.universalcraft.world.mixin;

import com.mojang.serialization.MapCodec;
import org.spongepowered.asm.mixin.Mixin;

/** Restores MapCodec.codec() for mods built against DFU versions that provided the wrapper method. */
@Mixin(MapCodec.class)
abstract class MapCodecCompatMixin<A> {
    @SuppressWarnings("unchecked")
    public MapCodec<A> codec() {
        return (MapCodec<A>) (Object) this;
    }
}
