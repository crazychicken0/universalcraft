package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** One of the game's own registries, seen through Forge's interface. */
public final class VanillaRegistry<V> extends net.minecraftforge.registries.ForgeRegistry<V> {
    private static final Map<Registry<?>, Map<ResourceLocation, ResourceLocation>> PENDING_ALIASES =
            Collections.synchronizedMap(new IdentityHashMap<>());
    private final Registry<V> registry;

    public VanillaRegistry(Registry<V> registry) {
        this.registry = registry;
    }

    public Registry<V> registry() {
        return registry;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof VanillaRegistry<?> other && other.registry == registry;
    }

    @Override
    public int hashCode() {
        return registry.hashCode();
    }

    @Override
    public void addAlias(ResourceLocation from, ResourceLocation to) {
        synchronized (PENDING_ALIASES) {
            PENDING_ALIASES.computeIfAbsent(registry, ignored -> new java.util.LinkedHashMap<>()).put(from, to);
        }
    }

    /** Forge aliases may name an entry another mod registers later in this registry pass. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void addAlias(Registry<?> registry, String from, String to) {
        new VanillaRegistry((Registry) registry).addAlias(ResourceLocation.parse(from), ResourceLocation.parse(to));
    }

    /** Applies aliases after all mod registrations have run, leaving aliases for genuinely removed entries unused. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void resolvePendingAliases() {
        synchronized (PENDING_ALIASES) {
            Iterator<Map.Entry<Registry<?>, Map<ResourceLocation, ResourceLocation>>> registries = PENDING_ALIASES.entrySet().iterator();
            while (registries.hasNext()) {
                Map.Entry<Registry<?>, Map<ResourceLocation, ResourceLocation>> pending = registries.next();
                Registry registry = pending.getKey();
                Iterator<Map.Entry<ResourceLocation, ResourceLocation>> aliases = pending.getValue().entrySet().iterator();
                while (aliases.hasNext()) {
                    Map.Entry<ResourceLocation, ResourceLocation> alias = aliases.next();
                    if (!registry.containsKey(alias.getValue())) continue;
                    if (!registry.containsKey(alias.getKey())) {
                        ((net.fabricmc.fabric.api.event.registry.FabricRegistry) registry).addAlias(alias.getKey(), alias.getValue());
                    }
                    aliases.remove();
                }
                if (pending.getValue().isEmpty()) registries.remove();
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public ResourceKey<Registry<V>> getRegistryKey() {
        return (ResourceKey<Registry<V>>) registry.key();
    }

    @Override
    public ResourceLocation getRegistryName() {
        return registry.key().location();
    }

    @Override
    public void register(String key, V value) {
        register(ResourceLocation.parse(key), value);
    }

    @Override
    public void register(ResourceLocation key, V value) {
        ForgeRegistration.registerExisting(registry, key, value);
    }

    @Override
    public boolean containsKey(ResourceLocation key) {
        return registry.containsKey(key);
    }

    @Override
    public boolean containsValue(V value) {
        return registry.getResourceKey(game(value)).isPresent();
    }

    @Override
    public boolean isEmpty() {
        return registry.keySet().isEmpty();
    }

    @Override
    public V getValue(ResourceLocation key) {
        return mod(registry.getValue(key));
    }

    @Override
    public ResourceLocation getKey(V value) {
        return registry.getKey(game(value));
    }

    @Override
    public ResourceLocation getDefaultKey() {
        return registry instanceof DefaultedRegistry<V> d ? d.getDefaultKey() : null;
    }

    @Override
    public Optional<ResourceKey<V>> getResourceKey(V value) {
        return registry.getResourceKey(game(value));
    }

    @Override
    public Set<ResourceLocation> getKeys() {
        return registry.keySet();
    }

    @Override
    public Collection<V> getValues() {
        return registry.stream().map(this::mod).toList();
    }

    @Override
    public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
        return registry.entrySet();
    }

    @Override
    public Codec<V> getCodec() {
        return registry.byNameCodec();
    }

    @Override
    public Optional<Holder<V>> getHolder(ResourceKey<V> key) {
        return getHolder(key.location());
    }

    @Override
    public Optional<Holder<V>> getHolder(ResourceLocation location) {
        return registry.get(location).map(h -> h);
    }

    @Override
    public Optional<Holder<V>> getHolder(V value) {
        return registry.getResourceKey(game(value)).flatMap(this::getHolder);
    }

    @Override
    public Optional<Holder.Reference<V>> getDelegate(ResourceKey<V> key) {
        return registry.get(key.location());
    }

    @Override
    public Optional<Holder.Reference<V>> getDelegate(ResourceLocation key) {
        return registry.get(key);
    }

    @Override
    public Optional<Holder.Reference<V>> getDelegate(V value) {
        return registry.getResourceKey(game(value)).flatMap(this::getDelegate);
    }

    @Override
    public Holder.Reference<V> getDelegateOrThrow(ResourceKey<V> key) {
        return getDelegate(key).orElseThrow(() -> new IllegalArgumentException("No delegate exists for key " + key));
    }

    @Override
    public Holder.Reference<V> getDelegateOrThrow(ResourceLocation key) {
        return getDelegate(key).orElseThrow(() -> new IllegalArgumentException("No delegate exists for key " + key));
    }

    @Override
    public Holder.Reference<V> getDelegateOrThrow(V value) {
        return getDelegate(value).orElseThrow(() -> new IllegalArgumentException("No delegate exists for value " + value));
    }

    // tinkers15: entries a mod has and the game keeps can differ (26.4's recipe serializers; see RegistryValues).
    @SuppressWarnings("unchecked")
    private V game(V value) {
        return (V) RegistryValues.toGame(registry, value);
    }

    @SuppressWarnings("unchecked")
    private V mod(V value) {
        return value == null ? null : (V) RegistryValues.toMod(registry, value);
    }

    @Override
    public Iterator<V> iterator() {
        return List.copyOf(getValues()).iterator();
    }
}
