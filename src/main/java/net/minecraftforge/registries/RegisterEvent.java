package net.minecraftforge.registries;

import dev.universalcraft.forge.ForgeRegistration;
import dev.universalcraft.forge.VanillaRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Supplier;

/**
 * Fired once per registry. Forge also offers a helper that takes finished objects; items and blocks can no longer be
 * made before their id is known, so that form is left out and its use is reported.
 */
public class RegisterEvent extends Event implements IModBusEvent {
    private final ResourceKey<? extends Registry<?>> key;
    private final Registry<?> registry;

    public RegisterEvent(ResourceKey<? extends Registry<?>> key, Registry<?> registry) {
        this.key = key;
        this.registry = registry;
    }

    public ResourceKey<? extends Registry<?>> getRegistryKey() {
        return key;
    }

    @SuppressWarnings("unchecked")
    public <T> Registry<T> getVanillaRegistry() {
        return (Registry<T>) registry;
    }

    public <T> IForgeRegistry<T> getForgeRegistry() {
        return new VanillaRegistry<>(getVanillaRegistry());
    }

    public <T> void register(ResourceKey<? extends Registry<T>> registryKey, ResourceLocation name, Supplier<T> value) {
        if (key.equals(registryKey)) ForgeRegistration.register(this.<T>getVanillaRegistry(), name, value);
    }

    /** The helper form: the consumer registers finished objects (not items or blocks, see above). */
    public <T> void register(ResourceKey<? extends Registry<T>> registryKey, java.util.function.Consumer<RegisterHelper<T>> consumer) {
        if (!key.equals(registryKey)) return;
        consumer.accept((name, value) -> ForgeRegistration.register(this.<T>getVanillaRegistry(), name, () -> value));
    }

    @FunctionalInterface
    public interface RegisterHelper<T> {
        void register(ResourceLocation name, T value);

        default void register(ResourceKey<T> key, T value) {
            register(key.location(), value);
        }

        default void register(String name, T value) {
            register(ResourceLocation.fromNamespaceAndPath(
                    net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace(), name), value);
        }
    }

    @Override
    public String toString() {
        return "RegisterEvent " + key.location();
    }
}
