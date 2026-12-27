package net.neoforged.neoforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lets mods add reload listeners, which run after the game's own. Dependencies may be declared between the listeners
 * added here; the game's listeners are not named here, so a dependency on one of them is refused.
 */
public abstract class SortedReloadListenerEvent extends Event {
    private final Map<ResourceLocation, PreparableReloadListener> registry = new LinkedHashMap<>();
    private final Map<ResourceLocation, Set<ResourceLocation>> after = new HashMap<>();

    protected SortedReloadListenerEvent() {
    }

    public void addListener(ResourceLocation key, PreparableReloadListener listener) {
        if (registry.putIfAbsent(key, listener) != null) throw new IllegalArgumentException("Attempted to register two reload listeners with the same key: " + key);
    }

    /** {@code dependent} runs after {@code dependency}. */
    public void addDependency(ResourceLocation dependency, ResourceLocation dependent) {
        if (!registry.containsKey(dependency)) throw new IllegalArgumentException("Unknown reload listener " + dependency);
        if (!registry.containsKey(dependent)) throw new IllegalArgumentException("Unknown reload listener " + dependent);
        after.computeIfAbsent(dependent, k -> new LinkedHashSet<>()).add(dependency);
    }

    public Map<ResourceLocation, PreparableReloadListener> getRegistry() {
        return Collections.unmodifiableMap(registry);
    }

    /** Not part of NeoForge: the listeners in an order that keeps every dependency. */
    public List<PreparableReloadListener> sorted() {
        List<PreparableReloadListener> out = new ArrayList<>();
        Set<ResourceLocation> done = new HashSet<>(), visiting = new HashSet<>();
        for (ResourceLocation key : registry.keySet()) visit(key, done, visiting, out);
        return out;
    }

    private void visit(ResourceLocation key, Set<ResourceLocation> done, Set<ResourceLocation> visiting, List<PreparableReloadListener> out) {
        if (done.contains(key)) return;
        if (!visiting.add(key)) throw new IllegalStateException("Reload listeners depend on each other in a cycle through " + key);
        for (ResourceLocation d : after.getOrDefault(key, Set.of())) visit(d, done, visiting, out);
        done.add(key);
        out.add(registry.get(key));
    }
}
