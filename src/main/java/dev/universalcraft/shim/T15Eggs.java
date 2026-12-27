package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.Optional;

/** tinkers15: SpawnEggItem as 1.20.1 had it (tinkers15.rules). 26.4 has its own copy (fabric-26). */
public final class T15Eggs {
    private T15Eggs() { }

    /**
     * SpawnEggItem.getType(CompoundTag): the "id" of the tag's "EntityTag" compound if it names an entity type, else
     * the egg's own type (the one a fresh egg of this item spawns).
     */
    public static EntityType<?> typeFromTag(SpawnEggItem egg, CompoundTag tag) {
        if (tag != null) {
            Optional<String> id = tag.getCompoundOrEmpty("EntityTag").getString("id");
            ResourceLocation key = id.map(ResourceLocation::tryParse).orElse(null);
            if (key != null) {
                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).map(t -> t);
                if (type.isPresent()) return type.get();
            }
        }
        return egg.getType(new ItemStack(egg));
    }
}
