package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public class ModLoadedCondition implements ICondition {
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "mod_loaded");
    private final String modid;

    public ModLoadedCondition(String modid) {
        this.modid = modid;
    }

    @Override public ResourceLocation getID() { return NAME; }

    /** Forge mods by their Forge id, and every Fabric mod by its own. */
    @Override
    public boolean test(IContext context) {
        return net.minecraftforge.fml.ModList.get().isLoaded(modid) || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(modid);
    }

    @Override public String toString() { return "mod_loaded(\"" + modid + "\")"; }

    public static class Serializer implements IConditionSerializer<ModLoadedCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, ModLoadedCondition value) { json.addProperty("modid", value.modid); }
        @Override public ModLoadedCondition read(JsonObject json) { return new ModLoadedCondition(GsonHelper.getAsString(json, "modid")); }
        @Override public ResourceLocation getID() { return NAME; }
    }
}
