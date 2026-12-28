package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.function.Consumer;

/** Registries filled from data packs; they are Fabric's dynamic registries. */
public abstract class DataPackRegistryEvent extends Event implements IModBusEvent {
    public static final class NewRegistry extends DataPackRegistryEvent {
        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
            DynamicRegistries.register(key, codec);
        }

        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> network) {
            if (network == null) DynamicRegistries.register(key, codec);
            else DynamicRegistries.registerSynced(key, codec, network);
        }

        /** The builder settings (ids, callbacks) have nothing to act on here. */
        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> network, Consumer<RegistryBuilder<T>> builder) {
            dataPackRegistry(key, codec, network);
        }
    }
}
