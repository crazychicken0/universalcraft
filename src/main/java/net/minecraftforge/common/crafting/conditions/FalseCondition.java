package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public final class FalseCondition implements ICondition {
    public static final FalseCondition INSTANCE = new FalseCondition();
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "false");

    private FalseCondition() {
    }

    @Override public ResourceLocation getID() { return NAME; }
    @Override public boolean test(IContext context) { return false; }
    @Override public String toString() { return "false"; }

    public static class Serializer implements IConditionSerializer<FalseCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, FalseCondition value) { }
        @Override public FalseCondition read(JsonObject json) { return FalseCondition.INSTANCE; }
        @Override public ResourceLocation getID() { return NAME; }
    }
}
