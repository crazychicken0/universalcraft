package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public class TagEmptyCondition implements ICondition {
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "tag_empty");
    private final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag;

    public TagEmptyCondition(String location) {
        this(ResourceLocation.parse(location));
    }

    public TagEmptyCondition(String namespace, String path) {
        this(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    public TagEmptyCondition(ResourceLocation tag) {
        this.tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, tag);
    }

    @Override public ResourceLocation getID() { return NAME; }
    @Override public boolean test(IContext context) { return context.getTag(tag).isEmpty(); }
    @Override public String toString() { return "tag_empty(\"" + tag.location() + "\")"; }

    public static class Serializer implements IConditionSerializer<TagEmptyCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, TagEmptyCondition value) { json.addProperty("tag", value.tag.location().toString()); }
        @Override public TagEmptyCondition read(JsonObject json) { return new TagEmptyCondition(GsonHelper.getAsString(json, "tag")); }
        @Override public ResourceLocation getID() { return NAME; }
    }
}
