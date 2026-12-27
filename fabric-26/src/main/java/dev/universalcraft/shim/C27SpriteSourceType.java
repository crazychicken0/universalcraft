package dev.universalcraft.shim;

import com.mojang.serialization.Codec;

/** SpriteSourceType of 1.20.1, gone since 1.21.4 (class rule in client27-26.rules); it only keeps the codec. */
public record C27SpriteSourceType(Codec<?> codec) {
}
