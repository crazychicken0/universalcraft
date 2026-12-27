// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * tinkers17: Forge 1.20.1's MissingMappingsEvent, which Forge posted when a saved world named registry entries that no
 * mod registers any more, so mods could remap renamed ids. Fabric has no such pass (its registry sync leaves unknown
 * ids out), so nothing posts this event and listeners are never called. That is harmless for worlds made with the
 * current mod version, which hold no old ids; worlds saved with an older version of a mod lose the entries it renamed,
 * as they would on Fabric anyway. The type exists so that mods registering a listener for it load.
 */
public class MissingMappingsEvent extends Event {
    private final ResourceKey<? extends Registry<?>> key;
    private final List<Mapping<?>> mappings;

    public MissingMappingsEvent(ResourceKey<? extends Registry<?>> key, List<Mapping<?>> mappings) {
        this.key = key;
        this.mappings = List.copyOf(mappings);
    }

    public ResourceKey<? extends Registry<?>> getKey() {
        return key;
    }

    /** Forge: the missing entries of the registry whose ids are in the given namespace. */
    @SuppressWarnings("unchecked")
    public <T> List<Mapping<T>> getMappings(ResourceKey<? extends Registry<T>> registry, String namespace) {
        return (List<Mapping<T>>) (List<?>) mappings.stream()
            .filter(m -> registry.equals(key) && m.getKey().getNamespace().equals(namespace)).toList();
    }

    /** Forge: all missing entries of the registry. */
    @SuppressWarnings("unchecked")
    public <T> List<Mapping<T>> getAllMappings(ResourceKey<? extends Registry<T>> registry) {
        return registry.equals(key) ? (List<Mapping<T>>) (List<?>) mappings : List.of();
    }

    public enum Action { DEFAULT, IGNORE, WARN, FAIL, REMAP }

    public static class Mapping<T> {
        private final ResourceLocation key;
        private Action action = Action.DEFAULT;
        private T target;

        public Mapping(ResourceLocation key) {
            this.key = key;
        }

        public ResourceLocation getKey() {
            return key;
        }

        public void ignore() { action = Action.IGNORE; }

        public void warn() { action = Action.WARN; }

        public void fail() { action = Action.FAIL; }

        public void remap(T target) {
            this.target = target;
            action = Action.REMAP;
        }

        public Action getAction() { return action; }

        public T getTarget() { return target; }
    }
}
