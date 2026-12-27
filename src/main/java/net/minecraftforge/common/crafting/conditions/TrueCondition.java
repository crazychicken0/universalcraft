package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public final class TrueCondition implements ICondition {
    public static final TrueCondition INSTANCE = new TrueCondition();
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "true");

    private TrueCondition() {
    }

    @Override public ResourceLocation getID() { return NAME; }
    @Override public boolean test(IContext context) { return true; }
    @Override public String toString() { return "true"; }

    public static class Serializer implements IConditionSerializer<TrueCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, TrueCondition value) { }
        @Override public TrueCondition read(JsonObject json) { return TrueCondition.INSTANCE; }
        @Override public ResourceLocation getID() { return NAME; }
    }
}
