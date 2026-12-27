package dev.universalcraft.forge;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fluids.FluidType;

/** Forge's own registry of fluid types, forge:fluid_type, with the game's three types in it. */
public final class ForgeFluidTypes {
    public static final ResourceKey<Registry<FluidType>> KEY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "fluid_type"));

    private static MappedRegistry<FluidType> registry;

    private ForgeFluidTypes() { }

    /** The registry; made, and listed among the game's registries when they are still open, on first use. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized Registry<FluidType> registry() {
        if (registry != null) return registry;
        registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        Registry.register(registry, ResourceLocation.fromNamespaceAndPath("minecraft", "empty"), ForgeFluids.EMPTY_TYPE);
        Registry.register(registry, ResourceLocation.fromNamespaceAndPath("minecraft", "water"), ForgeFluids.WATER_TYPE);
        Registry.register(registry, ResourceLocation.fromNamespaceAndPath("minecraft", "lava"), ForgeFluids.LAVA_TYPE);
        try {
            Registry.register((Registry) BuiltInRegistries.REGISTRY, KEY.location(), registry);
        } catch (IllegalStateException frozen) {
            // Without Fabric API the game's registries close before mods start; ForgeBootstrap still fills this one.
        }
        return registry;
    }

    public static ResourceLocation key(FluidType type) {
        return registry == null ? null : registry.getKey(type);
    }
}
