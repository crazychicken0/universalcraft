package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** Calls of 1.20.1 that the game changed (the 26.4 copy has many more). */
public final class M26Mantle {
    private M26Mantle() { }

    /** EntityType.Builder.build(id) takes the registry key now, which also names the type's translation and loot. */
    @SuppressWarnings("rawtypes")
    public static EntityType buildEntityType(EntityType.Builder builder, String id) {
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(id)));
    }
}