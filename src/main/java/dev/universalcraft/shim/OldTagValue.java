package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Stands in for Ingredient.TagValue (removed in 1.21.2): the items of a tag, read each time they are asked for. As
 * Forge patched it, an empty tag lists one barrier named after the tag. Members under the names mods use.
 */
public class OldTagValue implements OldIngredientValue {
    private final TagKey<Item> field_9022;

    public OldTagValue(TagKey<Item> tag) {
        this.field_9022 = tag;
    }

    /** getItems */
    @Override
    public Collection<ItemStack> method_8108() {
        return items(field_9022);
    }

    /** serialize */
    @Override
    public JsonObject method_8109() {
        JsonObject json = new JsonObject();
        json.addProperty("tag", field_9022.location().toString());
        return json;
    }

    /** The tag, for UniversalCraft's own classes. */
    public TagKey<Item> universalcraft$tag() {
        return field_9022;
    }

    static List<ItemStack> items(TagKey<Item> tag) {
        List<ItemStack> list = new ArrayList<>();
        HolderSet.Named<Item> set = WorldRegistries.getOrCreateTag(BuiltInRegistries.ITEM, tag);
        // tinkers25: a tag no data pack defines is never bound and throws when read; to Forge it was an empty tag.
        if (set.isBound()) for (Holder<Item> h : set) list.add(new ItemStack(h));
        if (list.isEmpty()) {
            ItemStack barrier = new ItemStack(Blocks.BARRIER);
            barrier.set(DataComponents.CUSTOM_NAME, Component.literal("Empty Tag: " + tag.location()));
            list.add(barrier);
        }
        return list;
    }
}
