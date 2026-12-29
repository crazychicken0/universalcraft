package dev.universalcraft.shim;

import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Registries.ARMOR_MATERIAL, which 26.4 does not have. */
public final class NeoArmors {
    private static final ResourceKey<Registry<NeoArmorMaterial>> KEY = ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("armor_material"));
    private static Registry<NeoArmorMaterial> registry;

    private NeoArmors() { }

    public static synchronized ResourceKey<Registry<NeoArmorMaterial>> key() {
        if (registry == null) registry = FabricRegistryBuilder.create(KEY).buildAndRegister();
        return KEY;
    }
}
