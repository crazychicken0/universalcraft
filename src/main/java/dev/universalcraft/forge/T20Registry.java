package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** A Forge registry over a game registry that is looked up at each call (data registries change with the world). */
public class T20Registry<V> implements IForgeRegistry<V> {
    private final Supplier<Registry<V>> registry;

    private ResourceKey<Registry<V>> key;

    /** client27: with the key known, asking for it needs no world (DeferredRegister.create does, at start-up). */
    public T20Registry(ResourceKey<Registry<V>> key, Supplier<Registry<V>> registry) {
        this(registry);
        this.key = key;
    }

    public T20Registry(Supplier<Registry<V>> registry) {
        this.registry = registry;
    }

    private VanillaRegistry<V> now() {
        return new VanillaRegistry<>(registry.get());
    }

    @Override public ResourceKey<Registry<V>> getRegistryKey() { return key != null ? key : now().getRegistryKey(); }
    @Override public ResourceLocation getRegistryName() { return key != null ? key.location() : now().getRegistryName(); }
    @Override public void register(String key, V value) { register(ResourceLocation.parse(key), value); }
    @Override public void register(ResourceLocation key, V value) {
        throw new UnsupportedOperationException("UniversalCraft: " + getRegistryName() + " is filled from data here, cannot register " + key);
    }
    @Override public boolean containsKey(ResourceLocation key) { return now().containsKey(key); }
    @Override public boolean containsValue(V value) { return now().containsValue(value); }
    @Override public boolean isEmpty() { return now().isEmpty(); }
    @Override public V getValue(ResourceLocation key) { return now().getValue(key); }
    @Override public ResourceLocation getKey(V value) { return now().getKey(value); }
    @Override public ResourceLocation getDefaultKey() { return now().getDefaultKey(); }
    @Override public Optional<ResourceKey<V>> getResourceKey(V value) { return now().getResourceKey(value); }
    @Override public Set<ResourceLocation> getKeys() { return now().getKeys(); }
    @Override public Collection<V> getValues() { return now().getValues(); }
    @Override public Set<Map.Entry<ResourceKey<V>, V>> getEntries() { return now().getEntries(); }
    @Override public Codec<V> getCodec() { return Codec.lazyInitialized(() -> now().getCodec()); }
    @Override public Optional<Holder<V>> getHolder(ResourceKey<V> key) { return now().getHolder(key); }
    @Override public Optional<Holder<V>> getHolder(ResourceLocation location) { return now().getHolder(location); }
    @Override public Optional<Holder<V>> getHolder(V value) { return now().getHolder(value); }
    @Override public Optional<Holder.Reference<V>> getDelegate(ResourceKey<V> key) { return now().getDelegate(key); }
    @Override public Holder.Reference<V> getDelegateOrThrow(ResourceKey<V> key) { return now().getDelegateOrThrow(key); }
    @Override public Optional<Holder.Reference<V>> getDelegate(ResourceLocation key) { return now().getDelegate(key); }
    @Override public Holder.Reference<V> getDelegateOrThrow(ResourceLocation key) { return now().getDelegateOrThrow(key); }
    @Override public Optional<Holder.Reference<V>> getDelegate(V value) { return now().getDelegate(value); }
    @Override public Holder.Reference<V> getDelegateOrThrow(V value) { return now().getDelegateOrThrow(value); }
    @Override public Iterator<V> iterator() { return now().iterator(); }
}
