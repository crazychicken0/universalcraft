package dev.universalcraft.b39;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Items and blocks made without an id. Since 1.21.2 their properties must carry it, and mods written for earlier
 * versions register an object they built before, so there is nothing to give. Such an object gets a placeholder id and
 * is named properly when it is registered (see the mixins in {@code b39.mixin}).
 */
public final class Unnamed {
    private static final String NAMESPACE = "uc_unnamed";
    private static final AtomicInteger NEXT = new AtomicInteger();

    private Unnamed() { }

    public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry) {
        return ResourceKey.create(registry, ResourceLocation.fromNamespaceAndPath(NAMESPACE, "n" + NEXT.incrementAndGet()));
    }

    /** Whether a name, key or loot table still says the placeholder. */
    public static boolean is(Object named) {
        return String.valueOf(named).contains(NAMESPACE);
    }
}
