package net.minecraftforge.common.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import dev.universalcraft.shim.IngredientJson;
import dev.universalcraft.shim.OldIngredients;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntComparators;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Forge's "forge:intersection": what every one of several ingredients matches. */
public class IntersectionIngredient extends AbstractIngredient {
    private final List<Ingredient> children;
    private ItemStack[] stacks;
    private IntList itemIds;

    protected IntersectionIngredient(List<Ingredient> children) {
        if (children.size() < 2) throw new IllegalArgumentException("Cannot create an intersection ingredient with fewer than two children");
        this.children = List.copyOf(children);
    }

    public static Ingredient of(Ingredient... children) {
        if (children.length == 0) throw new IllegalArgumentException("Cannot create an intersection ingredient with no children");
        if (children.length == 1) return children[0];
        return new IntersectionIngredient(Arrays.asList(children));
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (Ingredient c : children) if (!c.test(stack)) return false;
        return true;
    }

    @Override
    public ItemStack[] getItems() {
        if (stacks == null || checkInvalidation()) {
            markValid();
            stacks = Arrays.stream(OldIngredients.getItems(children.get(0))).filter(this::test).toArray(ItemStack[]::new);
        }
        return stacks;
    }

    @Override
    public boolean isEmpty() {
        return children.stream().anyMatch(Ingredient::isEmpty);
    }

    @Override
    public boolean isSimple() {
        return children.stream().allMatch(OldIngredients::isSimple);
    }

    @Override
    protected void invalidate() {
        super.invalidate();
        stacks = null;
        itemIds = null;
    }

    @Override
    public IntList getStackingIds() {
        if (itemIds == null || checkInvalidation()) {
            ItemStack[] items = getItems();
            markValid();
            itemIds = new IntArrayList(items.length);
            for (ItemStack s : items) itemIds.add(BuiltInRegistries.ITEM.getId(s.getItem()));
            itemIds.sort(IntComparators.NATURAL_COMPARATOR);
        }
        return itemIds;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE).toString());
        JsonArray array = new JsonArray();
        for (Ingredient c : children) array.add(IngredientJson.toJson(c));
        json.add("children", array);
        return json;
    }

    @Override
    public IIngredientSerializer<IntersectionIngredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    public static class Serializer implements IIngredientSerializer<IntersectionIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public IntersectionIngredient parse(JsonObject json) {
            if (!json.has("children") || !json.get("children").isJsonArray()) throw new JsonSyntaxException("No children for an intersection ingredient");
            List<Ingredient> children = new ArrayList<>();
            for (JsonElement e : json.getAsJsonArray("children")) children.add(IngredientJson.fromJson(e));
            if (children.size() < 2) throw new JsonSyntaxException("An intersection ingredient needs at least two children");
            return new IntersectionIngredient(children);
        }

        @Override
        public IntersectionIngredient parse(FriendlyByteBuf buffer) {
            int count = buffer.readVarInt();
            List<Ingredient> children = new ArrayList<>(count);
            for (int i = 0; i < count; i++) children.add(IngredientJson.fromNetwork(buffer));
            return new IntersectionIngredient(children);
        }

        @Override
        public void write(FriendlyByteBuf buffer, IntersectionIngredient ingredient) {
            buffer.writeVarInt(ingredient.children.size());
            for (Ingredient c : ingredient.children) IngredientJson.toNetwork(c, buffer);
        }
    }
}