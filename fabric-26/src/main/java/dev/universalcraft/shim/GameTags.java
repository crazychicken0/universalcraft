package dev.universalcraft.shim;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/** A game tag whose constant the game no longer has (see core/GameTags). */
public final class GameTags {
    private GameTags() { }

    public static <T> TagKey<T> of(String registry, String id) {
        return TagKey.create(ResourceKey.<T>createRegistryKey(Identifier.withDefaultNamespace(registry)), Identifier.parse(id));
    }
}
