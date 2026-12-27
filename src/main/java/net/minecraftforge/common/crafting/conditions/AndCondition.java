// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public class AndCondition implements ICondition {
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "and");
    private final ICondition[] children;

    public AndCondition(ICondition... values) {
        if (values == null || values.length == 0) throw new IllegalArgumentException("Values must not be empty");
        for (ICondition child : values) if (child == null) throw new IllegalArgumentException("Value must not be null");
        this.children = values;
    }

    @Override public ResourceLocation getID() { return NAME; }

    @Override
    public boolean test(IContext context) {
        for (ICondition child : children) if (!child.test(context)) return false;
        return true;
    }

    @Override public String toString() { return String.join(" && ", java.util.Arrays.stream(children).map(String::valueOf).toList()); }

    public static class Serializer implements IConditionSerializer<AndCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, AndCondition value) {
            JsonArray values = new JsonArray();
            for (ICondition child : value.children) values.add(CraftingHelper.serialize(child));
            json.add("values", values);
        }

        @Override
        public AndCondition read(JsonObject json) {
            java.util.List<ICondition> children = new java.util.ArrayList<>();
            for (JsonElement j : GsonHelper.getAsJsonArray(json, "values")) {
                if (!j.isJsonObject()) throw new JsonSyntaxException("And condition values must be an array of JsonObjects");
                children.add(CraftingHelper.getCondition(j.getAsJsonObject()));
            }
            return new AndCondition(children.toArray(new ICondition[0]));
        }

        @Override public ResourceLocation getID() { return NAME; }
    }
}
