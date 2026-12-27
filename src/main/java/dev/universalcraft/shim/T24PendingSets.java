package dev.universalcraft.shim;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * tinkers24: the tag sets a data reload has made but not yet put into the registry (26.4 reads recipes in between).
 * One asked for then has to be that very set, or it is never filled.
 */
public final class T24PendingSets {
    private static final Map<ResourceKey<?>, HolderLookup.RegistryLookup<?>> LOADING = new ConcurrentHashMap<>();

    private T24PendingSets() {
    }

    public static void loading(ResourceKey<?> registry, HolderLookup.RegistryLookup<?> pending) {
        LOADING.put(registry, pending);
    }

    @SuppressWarnings("unchecked")
    static <T> Optional<HolderSet.Named<T>> get(TagKey<T> tag) {
        HolderLookup.RegistryLookup<T> pending = (HolderLookup.RegistryLookup<T>) LOADING.get(tag.registry());
        return pending == null ? Optional.empty() : pending.get(tag);
    }
}