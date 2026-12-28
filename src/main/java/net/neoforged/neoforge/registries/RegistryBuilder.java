package net.neoforged.neoforge.registries;

import com.mojang.serialization.Lifecycle;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.callback.AddCallback;
import net.neoforged.neoforge.registries.callback.BakeCallback;
import net.neoforged.neoforge.registries.callback.ClearCallback;
import net.neoforged.neoforge.registries.callback.RegistryCallback;

import java.util.ArrayList;
import java.util.List;

/** Makes a mod's own registry as an ordinary game registry. It joins the root registry through {@link NewRegistryEvent}. */
public class RegistryBuilder<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final List<RegistryCallback<T>> callbacks = new ArrayList<>();
    private ResourceLocation defaultKey;
    private boolean intrusiveHolders, sync;

    public RegistryBuilder(ResourceKey<? extends Registry<T>> registryKey) {
        this.registryKey = registryKey;
    }

    public RegistryBuilder<T> defaultKey(ResourceLocation key) {
        defaultKey = key;
        return this;
    }

    public RegistryBuilder<T> defaultKey(ResourceKey<T> key) {
        return defaultKey(key.location());
    }

    public RegistryBuilder<T> withIntrusiveHolders() {
        intrusiveHolders = true;
        return this;
    }

    public RegistryBuilder<T> callback(RegistryCallback<T> callback) {
        callbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> onAdd(AddCallback<T> callback) {
        return callback(callback);
    }

    public RegistryBuilder<T> onBake(BakeCallback<T> callback) {
        return callback(callback);
    }

    public RegistryBuilder<T> onClear(ClearCallback<T> callback) {
        return callback(callback);
    }

    /** The game's registries have no largest id to set. */
    public RegistryBuilder<T> maxId(int maxId) {
        return this;
    }

    public RegistryBuilder<T> sync(boolean sync) {
        this.sync = sync;
        return this;
    }

    public RegistryBuilder<T> disableRegistrationCheck() {
        return this;
    }

    public Registry<T> create() {
        MappedRegistry<T> registry = defaultKey != null
                ? new DefaultedMappedRegistry<>(defaultKey.toString(), registryKey, Lifecycle.stable(), intrusiveHolders)
                : new MappedRegistry<>(registryKey, Lifecycle.stable(), intrusiveHolders);
        if (sync) RegistryAttributeHolder.get(registry).addAttribute(RegistryAttribute.SYNCED);
        for (RegistryCallback<T> callback : callbacks) {
            if (callback instanceof AddCallback<T> add) {
                RegistryEntryAddedCallback.event(registry).register((raw, id, value) -> add.onAdd(registry, raw, ResourceKey.create(registry.key(), id), value));
            }
            // Registries are never cleared here, and are baked once everything has registered.
            if (callback instanceof BakeCallback<T> bake) NewRegistryEvent.bake(() -> bake.onBake(registry));
        }
        return registry;
    }
}
