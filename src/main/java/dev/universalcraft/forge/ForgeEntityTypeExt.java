package dev.universalcraft.forge;

import java.util.function.BiFunction;

/** Forge's custom client factory, kept by entity type builders and the types they build (T7EntityTypeMixin). */
public interface ForgeEntityTypeExt {
    BiFunction<?, ?, ?> universalcraft$clientFactory();

    void universalcraft$setClientFactory(BiFunction<?, ?, ?> factory);
}