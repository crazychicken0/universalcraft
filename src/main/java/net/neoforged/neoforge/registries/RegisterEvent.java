package net.neoforged.neoforge.registries;

import dev.universalcraft.neo.NeoRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class RegisterEvent extends Event implements IModBusEvent {
    private final ResourceKey<? extends Registry<?>> registryKey;
    private final Registry<?> registry;
    private final boolean legacy;

    /** Not part of NeoForge. */
    public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey, Registry<?> registry, boolean legacy) {
        this.registryKey = registryKey;
        this.registry = registry;
        this.legacy = legacy;
    }

    @SuppressWarnings("unchecked")
    public <T> void register(ResourceKey<? extends Registry<T>> key, ResourceLocation name, Supplier<T> value) {
        if (key.equals(registryKey)) NeoRegistries.add((Registry<T>) registry, name, value, legacy);
    }

    @SuppressWarnings("unchecked")
    public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<RegisterHelper<T>> consumer) {
        if (key.equals(registryKey)) consumer.accept((name, value) -> NeoRegistries.add((Registry<T>) registry, name, () -> value, legacy));
    }

    public ResourceKey<? extends Registry<?>> getRegistryKey() {
        return registryKey;
    }

    public Registry<?> getRegistry() {
        return registry;
    }

    @SuppressWarnings("unchecked")
    public <T> Registry<T> getRegistry(ResourceKey<? extends Registry<T>> key) {
        return key.equals(registryKey) ? (Registry<T>) registry : null;
    }

    public interface RegisterHelper<T> {
        default void register(ResourceKey<T> key, T value) {
            register(key.location(), value);
        }

        void register(ResourceLocation name, T value);
    }
}
