// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.crafting;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.universalcraft.shim.WorldStacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.crafting.conditions.AndCondition;
import net.minecraftforge.common.crafting.conditions.FalseCondition;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraftforge.common.crafting.conditions.ItemExistsCondition;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import net.minecraftforge.common.crafting.conditions.NotCondition;
import net.minecraftforge.common.crafting.conditions.OrCondition;
import net.minecraftforge.common.crafting.conditions.TagEmptyCondition;
import net.minecraftforge.common.crafting.conditions.TrueCondition;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge's recipe helper: data-loading conditions, item stacks in the old JSON form, and Forge's ingredient
 * serializers (kept by dev.universalcraft.forge.ForgeIngredients; Forge ingredients are Fabric custom ingredients).
 */
public class CraftingHelper {
    private static final Gson GSON = new GsonBuilder().create();
    private static final Map<ResourceLocation, IConditionSerializer<?>> CONDITIONS = new ConcurrentHashMap<>();

    static {
        register(AndCondition.Serializer.INSTANCE);
        register(FalseCondition.Serializer.INSTANCE);
        register(ItemExistsCondition.Serializer.INSTANCE);
        register(ModLoadedCondition.Serializer.INSTANCE);
        register(NotCondition.Serializer.INSTANCE);
        register(OrCondition.Serializer.INSTANCE);
        register(TrueCondition.Serializer.INSTANCE);
        register(TagEmptyCondition.Serializer.INSTANCE);
    }

    public static IConditionSerializer<?> register(IConditionSerializer<?> serializer) {
        ResourceLocation key = serializer.getID();
        if (CONDITIONS.putIfAbsent(key, serializer) != null) throw new IllegalStateException("Duplicate recipe condition serializer: " + key);
        return serializer;
    }

    public static <T extends net.minecraft.world.item.crafting.Ingredient> IIngredientSerializer<T> register(ResourceLocation key, IIngredientSerializer<T> serializer) {
        return dev.universalcraft.forge.ForgeIngredients.register(key, serializer);
    }

    @org.jetbrains.annotations.Nullable
    public static ResourceLocation getID(IIngredientSerializer<?> serializer) {
        return dev.universalcraft.forge.ForgeIngredients.id(serializer);
    }

    public static net.minecraft.world.item.crafting.Ingredient getIngredient(JsonElement json, boolean canBeEmpty) {
        return dev.universalcraft.forge.ForgeIngredients.fromJson(json, canBeEmpty);
    }

    public static net.minecraft.world.item.crafting.Ingredient getIngredient(ResourceLocation type, net.minecraft.network.FriendlyByteBuf buffer) {
        return dev.universalcraft.forge.ForgeIngredients.fromNetwork(type, buffer);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends net.minecraft.world.item.crafting.Ingredient> void write(net.minecraft.network.FriendlyByteBuf buffer, T ingredient) {
        IIngredientSerializer serializer = ingredient instanceof AbstractIngredient a ? a.getSerializer() : VanillaIngredientSerializer.INSTANCE;
        buffer.writeResourceLocation(getID(serializer));
        serializer.write(buffer, ingredient);
    }

    public static Item getItem(String itemName, boolean disallowsAirInRecipe) {
        ResourceLocation key = ResourceLocation.parse(itemName);
        if (!BuiltInRegistries.ITEM.containsKey(key)) throw new JsonSyntaxException("Unknown item '" + itemName + "'");
        Item item = BuiltInRegistries.ITEM.getValue(key);
        if (disallowsAirInRecipe && item == Items.AIR) throw new JsonSyntaxException("Invalid item: " + itemName);
        return item;
    }

    public static CompoundTag getNBT(JsonElement element) {
        try {
            return TagParser.parseCompoundFully(element.isJsonObject() ? GSON.toJson(element) : GsonHelper.convertToString(element, "nbt"));
        } catch (CommandSyntaxException e) {
            throw new JsonSyntaxException("Invalid NBT Entry: " + e);
        }
    }

    public static ItemStack getItemStack(JsonObject json, boolean readNBT) {
        return getItemStack(json, readNBT, false);
    }

    /** The old stack form: item, count and, when asked for, the item's old NBT, which becomes the matching components. */
    public static ItemStack getItemStack(JsonObject json, boolean readNBT, boolean disallowsAirInRecipe) {
        String itemName = GsonHelper.getAsString(json, "item");
        Item item = getItem(itemName, disallowsAirInRecipe);
        ItemStack stack = new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
        if (readNBT && json.has("nbt")) {
            CompoundTag nbt = getNBT(json.get("nbt"));
            if (nbt.contains("ForgeCaps")) throw new JsonSyntaxException("Forge capability data in a recipe stack is not supported: " + itemName);
            WorldStacks.setTag(stack, nbt);
        }
        return stack;
    }

    public static boolean processConditions(JsonObject json, String memberName, ICondition.IContext context) {
        return !json.has(memberName) || processConditions(GsonHelper.getAsJsonArray(json, memberName), context);
    }

    public static boolean processConditions(JsonArray conditions, ICondition.IContext context) {
        for (JsonElement e : conditions) {
            if (!e.isJsonObject()) throw new JsonSyntaxException("Conditions must be an array of JsonObjects");
            if (!getCondition(e.getAsJsonObject()).test(context)) return false;
        }
        return true;
    }

    public static ICondition getCondition(JsonObject json) {
        ResourceLocation type = ResourceLocation.parse(GsonHelper.getAsString(json, "type"));
        IConditionSerializer<?> serializer = CONDITIONS.get(type);
        if (serializer == null) throw new JsonSyntaxException("Unknown condition type: " + type);
        return serializer.read(json);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends ICondition> JsonObject serialize(T condition) {
        IConditionSerializer serializer = CONDITIONS.get(condition.getID());
        if (serializer == null) throw new JsonSyntaxException("Unknown condition type: " + condition.getID());
        return serializer.getJson(condition);
    }

    public static JsonArray serialize(ICondition... conditions) {
        JsonArray out = new JsonArray();
        for (ICondition c : conditions) out.add(serialize(c));
        return out;
    }
}
