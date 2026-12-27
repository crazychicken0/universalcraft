// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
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
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Forge's "forge:compound": any of several ingredients, as a JSON list of ingredients of different kinds gives. */
public class CompoundIngredient extends AbstractIngredient {
    private final List<Ingredient> children;
    private ItemStack[] stacks;
    private IntList itemIds;
    private final boolean isSimple;

    protected CompoundIngredient(List<Ingredient> children) {
        this.children = Collections.unmodifiableList(children);
        this.isSimple = children.stream().allMatch(OldIngredients::isSimple);
    }

    /** One child is returned as it is; none is an error. */
    public static Ingredient of(Ingredient... children) {
        if (children.length == 0) throw new IllegalArgumentException("Cannot create a compound ingredient with no children, use Ingredient.of() to create an empty ingredient");
        if (children.length == 1) return children[0];
        return new CompoundIngredient(new ArrayList<>(Arrays.asList(children)));
    }

    @Override
    public ItemStack[] getItems() {
        if (stacks == null || checkInvalidation()) {
            markValid();
            List<ItemStack> all = new ArrayList<>();
            for (Ingredient c : children) Collections.addAll(all, OldIngredients.getItems(c));
            stacks = all.toArray(ItemStack[]::new);
        }
        return stacks;
    }

    @Override
    public IntList getStackingIds() {
        if (itemIds == null || checkInvalidation()) {
            markValid();
            IntList ids = new IntArrayList();
            for (ItemStack s : getItems()) ids.add(BuiltInRegistries.ITEM.getId(s.getItem()));
            ids.sort(IntComparators.NATURAL_COMPARATOR);
            itemIds = ids;
        }
        return itemIds;
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null) return false;
        for (Ingredient c : children) if (c.test(stack)) return true;
        return false;
    }

    @Override
    protected void invalidate() {
        super.invalidate();
        itemIds = null;
        stacks = null;
    }

    @Override
    public boolean isSimple() {
        return isSimple;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    public Collection<Ingredient> getChildren() {
        return children;
    }

    @Override
    public JsonElement toJson() {
        if (children.size() == 1) return IngredientJson.toJson(children.get(0));
        JsonArray json = new JsonArray();
        for (Ingredient c : children) json.add(IngredientJson.toJson(c));
        return json;
    }

    @Override
    public boolean isEmpty() {
        for (Ingredient c : children) if (!c.isEmpty()) return false;
        return true;
    }

    public static class Serializer implements IIngredientSerializer<CompoundIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public CompoundIngredient parse(FriendlyByteBuf buffer) {
            int n = buffer.readVarInt();
            List<Ingredient> children = new ArrayList<>(n);
            for (int i = 0; i < n; i++) children.add(IngredientJson.fromNetwork(buffer));
            return new CompoundIngredient(children);
        }

        @Override
        public CompoundIngredient parse(JsonObject json) {
            throw new JsonSyntaxException("CompoundIngredient should not be directly referenced in json, just use an array of ingredients.");
        }

        @Override
        public void write(FriendlyByteBuf buffer, CompoundIngredient ingredient) {
            buffer.writeVarInt(ingredient.children.size());
            for (Ingredient c : ingredient.children) IngredientJson.toNetwork(c, buffer);
        }
    }
}
