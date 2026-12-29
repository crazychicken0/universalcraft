package net.minecraftforge.registries;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Registries filled from data packs; they are Fabric's dynamic registries. */
public class DataPackRegistryEvent extends Event implements IModBusEvent {
    public static class NewRegistry extends DataPackRegistryEvent {
        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
            DynamicRegistries.register(key, codec);
        }

        public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> network) {
            if (network == null) DynamicRegistries.register(key, codec);
            else DynamicRegistries.registerSynced(key, codec, network);
        }
    }
}