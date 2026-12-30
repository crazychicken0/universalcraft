package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;

import java.util.Optional;

/**
 * tinkers15: SpawnEggItem as 1.20.1 had it, for 26.4 (see the 1.21.10 copy). Here an egg's entity type is its item's
 * entity data component, and SpawnEggItem.byId gives the item's holder.
 */
public final class T15Eggs {
    private T15Eggs() { }

    /** SpawnEggItem.getType(CompoundTag): the tag's "EntityTag" "id" if it names an entity type, else the egg's own. */
    public static EntityType<?> typeFromTag(SpawnEggItem egg, CompoundTag tag) {
        if (tag != null) {
            Optional<String> id = tag.getCompoundOrEmpty("EntityTag").getString("id");
            Identifier key = id.map(Identifier::tryParse).orElse(null);
            if (key != null) {
                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).map(t -> t);
                if (type.isPresent()) return type.get();
            }
        }
        return TypedEntityData.getType(new ItemStack(egg));
    }

    /** The removed SpawnEggItem.getType(ItemStack), now carried by the item's typed entity data component. */
    public static EntityType<?> typeFromStack(SpawnEggItem egg, ItemStack stack) {
        return TypedEntityData.getType(stack);
    }

    /** SpawnEggItem.byId(EntityType): the egg for this type, or null if there is none. */
    public static SpawnEggItem eggFor(EntityType<?> type) {
        return SpawnEggItem.byId(type).map(Holder::value).filter(i -> i instanceof SpawnEggItem).map(i -> (SpawnEggItem) i).orElse(null);
    }
}
