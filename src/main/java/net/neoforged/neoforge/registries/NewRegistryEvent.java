package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.List;

/** Posted before anything registers, so that mods can add registries of their own. */
public class NewRegistryEvent extends Event implements IModBusEvent {
    private static final List<Runnable> BAKES = new ArrayList<>();

    public <T> Registry<T> create(RegistryBuilder<T> builder) {
        Registry<T> registry = builder.create();
        register(registry);
        return registry;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void register(Registry<T> registry) {
        Registry root = BuiltInRegistries.REGISTRY;
        if (!root.containsKey(registry.key().location())) Registry.register(root, registry.key().location(), registry);
    }

    static void bake(Runnable bake) {
        BAKES.add(bake);
    }

    /** Not part of NeoForge: runs the registries' bake callbacks. */
    public static void runBakes() {
        BAKES.forEach(Runnable::run);
        BAKES.clear();
    }
}
