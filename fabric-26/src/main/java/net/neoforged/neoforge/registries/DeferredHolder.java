package net.neoforged.neoforge.registries;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** A reference to a registry entry that may not be registered yet. */
public class DeferredHolder<R, T extends R> implements Holder<R>, Supplier<T> {
    protected final ResourceKey<R> key;
    private Holder<R> holder;

    protected DeferredHolder(ResourceKey<R> key) {
        this.key = key;
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> registry, Identifier id) {
        return create(ResourceKey.create(registry, id));
    }

    public static <R, T extends R> DeferredHolder<R, T> create(Identifier registry, Identifier id) {
        return create(ResourceKey.<R>createRegistryKey(registry), id);
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) {
        return new DeferredHolder<>(key);
    }

    @SuppressWarnings("unchecked")
    protected Registry<R> getRegistry() {
        return (Registry<R>) BuiltInRegistries.REGISTRY.getValue(key.registry());
    }

    private Holder<R> find() {
        if (holder == null) {
            Registry<R> registry = getRegistry();
            if (registry != null) holder = registry.get(key).orElse(null);
        }
        return holder;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T value() {
        Holder<R> h = find();
        if (h == null) throw new NullPointerException("Trying to access unbound value: " + key);
        // A recipe serializer the game holds as its record is the mod's own object to the mod.
        return (T) dev.universalcraft.forge.RegistryValues.toMod(getRegistry(), h.value());
    }

    @Override
    public T get() {
        return value();
    }

    public Optional<T> asOptional() {
        return isBound() ? Optional.of(value()) : Optional.empty();
    }

    public Identifier getId() {
        return key.identifier();
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    @Override
    public boolean isBound() {
        Holder<R> h = find();
        return h != null && h.isBound();
    }

    @Override
    public boolean areComponentsBound() {
        Holder<R> h = find();
        return h != null && h.areComponentsBound();
    }

    @Override
    public DataComponentMap components() {
        Holder<R> h = find();
        if (h == null) throw new NullPointerException("Trying to access unbound components: " + key);
        return h.components();
    }

    @Override
    public boolean is(Identifier id) {
        return id.equals(key.identifier());
    }

    @Override
    public boolean is(ResourceKey<R> other) {
        return other == key;
    }

    @Override
    public boolean is(Predicate<ResourceKey<R>> filter) {
        return filter.test(key);
    }

    @Override
    public boolean is(TagKey<R> tag) {
        Holder<R> h = find();
        return h != null && h.is(tag);
    }

    @Override
    @Deprecated
    public boolean is(Holder<R> other) {
        return other.is(key);
    }

    @Override
    public Stream<TagKey<R>> tags() {
        Holder<R> h = find();
        return h == null ? Stream.empty() : h.tags();
    }

    @Override
    public Either<ResourceKey<R>, R> unwrap() {
        return Either.left(key);
    }

    @Override
    public Optional<ResourceKey<R>> unwrapKey() {
        return Optional.of(key);
    }

    @Override
    public Kind kind() {
        return Kind.REFERENCE;
    }

    @Override
    public boolean canSerializeIn(HolderOwner<R> owner) {
        Holder<R> h = find();
        return h != null && h.canSerializeIn(owner);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Holder<?> h && h.kind() == Kind.REFERENCE && h.unwrapKey().orElse(null) == key;
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "DeferredHolder{" + key + "}";
    }
}
