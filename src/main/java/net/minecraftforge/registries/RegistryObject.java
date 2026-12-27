package net.minecraftforge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** A reference to a registry entry that may not exist yet. */
public final class RegistryObject<T> implements Supplier<T> {
    private final ResourceKey<T> key;
    private T value;

    private RegistryObject(ResourceKey<T> key) {
        this.key = key;
    }

    static <T> RegistryObject<T> of(ResourceKey<T> key) {
        return new RegistryObject<>(key);
    }

    @SuppressWarnings("unchecked")
    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, IForgeRegistry<T> registry) {
        return new RegistryObject<>((ResourceKey<U>) ResourceKey.create(registry.getRegistryKey(), name));
    }

    @SuppressWarnings("unchecked")
    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return new RegistryObject<>((ResourceKey<U>) ResourceKey.create(registryKey, name));
    }

    public static <T, U extends T> RegistryObject<U> createOptional(ResourceLocation name, ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return create(name, registryKey, modid);
    }

    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, ResourceLocation registryName, String modid) {
        return create(name, ResourceKey.<T>createRegistryKey(registryName), modid);
    }

    public static <T, U extends T> RegistryObject<U> createOptional(ResourceLocation name, ResourceLocation registryName, String modid) {
        return create(name, registryName, modid);
    }

    void set(T registered) {
        value = registered;
    }

    @SuppressWarnings("unchecked")
    private Registry<T> registry() {
        return (Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.registry());
    }

    @SuppressWarnings("unchecked")
    private T find() {
        if (value == null) {
            Registry<T> registry = registry();
            if (registry != null && registry.containsKey(key.location())) {
                value = (T) dev.universalcraft.forge.RegistryValues.toMod(registry, registry.getValue(key.location())); // tinkers15
            }
        }
        return value;
    }

    @Override
    public T get() {
        T v = find();
        if (v == null) throw new NullPointerException("Registry Object not present: " + key.location());
        return v;
    }

    public ResourceLocation getId() {
        return key.location();
    }

    public ResourceKey<T> getKey() {
        return key;
    }

    public Stream<T> stream() {
        return isPresent() ? Stream.of(get()) : Stream.of();
    }

    public boolean isPresent() {
        return find() != null;
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (isPresent()) consumer.accept(get());
    }

    public RegistryObject<T> filter(Predicate<? super T> predicate) {
        return !isPresent() || predicate.test(get()) ? this : new RegistryObject<>(ResourceKey.create(
                ResourceKey.<T>createRegistryKey(key.registry()), ResourceLocation.fromNamespaceAndPath("universalcraft", "empty")));
    }

    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
        return isPresent() ? Optional.ofNullable(mapper.apply(get())) : Optional.empty();
    }

    public <U> Optional<U> flatMap(Function<? super T, Optional<U>> mapper) {
        return isPresent() ? mapper.apply(get()) : Optional.empty();
    }

    public <U> Supplier<U> lazyMap(Function<? super T, ? extends U> mapper) {
        return () -> isPresent() ? mapper.apply(get()) : null;
    }

    public T orElse(T other) {
        return isPresent() ? get() : other;
    }

    public T orElseGet(Supplier<? extends T> other) {
        return isPresent() ? get() : other.get();
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exception) throws X {
        if (isPresent()) return get();
        throw exception.get();
    }

    public Optional<Holder<T>> getHolder() {
        Registry<T> registry = registry();
        return registry == null ? Optional.empty() : registry.get(key.location()).map(h -> h);
    }

    @Override
    public boolean equals(Object o) {
        return o == this || o instanceof RegistryObject<?> r && r.key == key;
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }
}
