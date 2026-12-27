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
 * Forge patched it, an empty tag lists one barrier named after the tag. The copy for 26.4, with the names of 1.20.1.
 */
public class OldTagValue implements OldIngredientValue {
    private final TagKey<Item> tag;

    public OldTagValue(TagKey<Item> tag) {
        this.tag = tag;
    }

    @Override
    public Collection<ItemStack> getItems() {
        return items(tag);
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("tag", tag.location().toString());
        return json;
    }

    /** The tag, for UniversalCraft's own classes. */
    public TagKey<Item> universalcraft$tag() {
        return tag;
    }

    static List<ItemStack> items(TagKey<Item> tag) {
        List<ItemStack> list = new ArrayList<>();
        for (Holder<Item> h : (HolderSet<Item>) WorldRegistries.getOrCreateTag(BuiltInRegistries.ITEM, tag)) list.add(new ItemStack(h));
        if (list.isEmpty()) {
            ItemStack barrier = new ItemStack(Blocks.BARRIER);
            barrier.set(DataComponents.CUSTOM_NAME, Component.literal("Empty Tag: " + tag.location()));
            list.add(barrier);
        }
        return list;
    }
}
