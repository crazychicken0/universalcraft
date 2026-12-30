package dev.universalcraft.shim;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/** Signature fixture for registry alias rule tests. */
public final class RegistryAliasTestShim {
    private RegistryAliasTestShim() { }

    public static void registryAlias(Registry<?> registry, ResourceLocation from, ResourceLocation to) { }
}
