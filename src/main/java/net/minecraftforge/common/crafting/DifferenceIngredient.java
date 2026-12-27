package net.minecraftforge.common.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.universalcraft.shim.IngredientJson;
import dev.universalcraft.shim.OldIngredients;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntComparators;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Forge's "forge:difference": what one ingredient matches and another does not. */
public class DifferenceIngredient extends AbstractIngredient {
    private final Ingredient base;
    private final Ingredient subtracted;
    private ItemStack[] filteredMatchingStacks;
    private IntList packedMatchingStacks;

    protected DifferenceIngredient(Ingredient base, Ingredient subtracted) {
        this.base = base;
        this.subtracted = subtracted;
    }

    public static DifferenceIngredient of(Ingredient base, Ingredient subtracted) {
        return new DifferenceIngredient(base, subtracted);
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return base.test(stack) && !subtracted.test(stack);
    }

    @Override
    public ItemStack[] getItems() {
        if (filteredMatchingStacks == null) {
            filteredMatchingStacks = Arrays.stream(OldIngredients.getItems(base)).filter(s -> !subtracted.test(s)).toArray(ItemStack[]::new);
        }
        return filteredMatchingStacks;
    }

    @Override
    public boolean isEmpty() {
        return base.isEmpty();
    }

    @Override
    public boolean isSimple() {
        return OldIngredients.isSimple(base) && OldIngredients.isSimple(subtracted);
    }

    @Override
    protected void invalidate() {
        super.invalidate();
        filteredMatchingStacks = null;
        packedMatchingStacks = null;
    }

    @Override
    public IntList getStackingIds() {
        if (packedMatchingStacks == null || checkInvalidation()) {
            markValid();
            ItemStack[] items = getItems();
            packedMatchingStacks = new IntArrayList(items.length);
            for (ItemStack s : items) packedMatchingStacks.add(BuiltInRegistries.ITEM.getId(s.getItem()));
            packedMatchingStacks.sort(IntComparators.NATURAL_COMPARATOR);
        }
        return packedMatchingStacks;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE).toString());
        json.add("base", IngredientJson.toJson(base));
        json.add("subtracted", IngredientJson.toJson(subtracted));
        return json;
    }

    @Override
    public IIngredientSerializer<DifferenceIngredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    public static class Serializer implements IIngredientSerializer<DifferenceIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public DifferenceIngredient parse(JsonObject json) {
            return new DifferenceIngredient(IngredientJson.fromJson(json.get("base")), IngredientJson.fromJson(json.get("subtracted")));
        }

        @Override
        public DifferenceIngredient parse(FriendlyByteBuf buffer) {
            return new DifferenceIngredient(IngredientJson.fromNetwork(buffer), IngredientJson.fromNetwork(buffer));
        }

        @Override
        public void write(FriendlyByteBuf buffer, DifferenceIngredient ingredient) {
            IngredientJson.toNetwork(ingredient.base, buffer);
            IngredientJson.toNetwork(ingredient.subtracted, buffer);
        }
    }
}
