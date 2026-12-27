package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * tinkers23 (26.4): the members of the tags being loaded. While data packs are read, a tag's holder set is not bound
 * yet, and Forge's conditions ask what is in it.
 */
public final class T23PendingTags {
    private static final Map<ResourceKey<?>, Map<?, ?>> LOADING = new ConcurrentHashMap<>();

    private T23PendingTags() {
    }

    public static void loading(ResourceKey<? extends Registry<?>> registry, Map<?, ?> tags) {
        LOADING.put(registry, tags);
    }

    /** The members of a tag of the last load (none for a tag it does not have), or null when its registry had no load. */
    @SuppressWarnings("unchecked")
    public static <T> @Nullable List<Holder<T>> members(TagKey<T> key) {
        Map<?, ?> tags = LOADING.get(key.registry());
        if (tags == null) return null;
        // A tag no file of the load names is empty; its holder set stays unbound until the load ends.
        List<Holder<T>> found = (List<Holder<T>>) tags.get(key);
        return found == null ? List.of() : found;
    }
}