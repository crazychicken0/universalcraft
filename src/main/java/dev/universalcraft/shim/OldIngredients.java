package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import dev.universalcraft.forge.ForgeIngredients;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntComparators;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.stream.Stream;
import net.fabricmc.fabric.impl.recipe.ingredient.CustomIngredientImpl;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;

/**
 * What Forge 1.20.1 gave every Ingredient, for calls on any ingredient: Forge's own (AbstractIngredient) answer
 * themselves, the game's from their items. Rules: tinkers5.rules.
 */
public final class OldIngredients {
    private OldIngredients() { }

    /** Ingredient.EMPTY */
    public static Ingredient empty() {
        return ForgeIngredients.empty();
    }

    /** Ingredient.getItems */
    public static ItemStack[] getItems(Ingredient i) {
        return i instanceof AbstractIngredient a ? a.getItems() : WorldMore.getItems(i);
    }

    /** Ingredient.toJson */
    public static JsonElement toJson(Ingredient i) {
        return ForgeIngredients.toJson(i);
    }

    /** Ingredient.getStackingIds: the items' registry ids, sorted. */
    public static IntList stackingIds(Ingredient i) {
        if (i instanceof AbstractIngredient a) return a.getStackingIds();
        ItemStack[] items = getItems(i);
        IntList ids = new IntArrayList(items.length);
        for (ItemStack s : items) ids.add(BuiltInRegistries.ITEM.getId(s.getItem()));
        ids.sort(IntComparators.NATURAL_COMPARATOR);
        return ids;
    }

    /** Ingredient.isSimple (Forge): the game's are; Fabric API's custom ones are when they need no stack test. */
    public static boolean isSimple(Ingredient i) {
        if (i instanceof AbstractIngredient a) return a.isSimple();
        return !(((Object) i) instanceof CustomIngredientImpl c) || !c.requiresTesting();
    }

    /** Ingredient.isVanilla (Forge): only the game's own kind. */
    public static boolean isVanilla(Ingredient i) {
        if (i instanceof AbstractIngredient a) return a.isVanilla();
        return !(((Object) i) instanceof CustomIngredientImpl);
    }

    /**
     * Ingredient.checkInvalidation (Forge). The game's ingredients cache no item lists today (they hold a holder set,
     * which follows tag reloads by itself), so for them there is nothing to drop and the answer is false.
     */
    public static boolean checkInvalidation(Ingredient i) {
        return i instanceof AbstractIngredient a && a.checkInvalidation();
    }

    /** Ingredient.fromValues */
    public static Ingredient fromValues(Stream<? extends OldIngredientValue> values) {
        return ForgeIngredients.fromValues(values);
    }

    /** Ingredient.valueFromJson */
    public static OldIngredientValue valueFromJson(com.google.gson.JsonObject json) {
        return ForgeIngredients.valueFromJson(json);
    }

    /** Ingredient.invalidateAll (Forge) */
    public static void invalidateAll() {
        ForgeIngredients.invalidateAll();
    }

    /** A buffer that can read and write stacks, with the registries of the running game when it had none. */
    public static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, WorldRegistries.current());
    }
}
