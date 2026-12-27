package net.minecraftforge.common.crafting;

import com.google.gson.JsonElement;
import dev.universalcraft.forge.ForgeIngredientBridge;
import dev.universalcraft.forge.ForgeIngredients;
import dev.universalcraft.shim.OldIngredientValue;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntComparators;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Arrays;
import java.util.stream.Stream;
import net.fabricmc.fabric.impl.recipe.ingredient.CustomIngredientImpl;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's base for custom ingredients. The game's Ingredient is final since 1.21.2 and holds only a set of items, so
 * this is a Fabric API custom ingredient (Fabric API opens Ingredient for exactly that): the game, recipes and Fabric
 * API's codecs see an Ingredient whose test, items and emptiness are the mod's own, and whose JSON and network forms
 * are those of the mod's IIngredientSerializer.
 *
 * <p>The members Forge gave every Ingredient (getItems, toJson, getStackingIds, isSimple, the invalidation counter)
 * are declared here under their Forge names; mods' overrides and calls are given those names by the tinkers5 rules,
 * and the same calls on the game's own ingredients go to OldIngredients. Needs Fabric API's recipe API at run time.
 */
public abstract class AbstractIngredient extends CustomIngredientImpl {
    private final OldIngredientValue[] values;
    private ItemStack[] itemStacks;
    private IntList stackingIds;
    private int invalidationCounter;

    protected AbstractIngredient() {
        this(Stream.empty());
    }

    protected AbstractIngredient(Stream<? extends OldIngredientValue> values) {
        super(ForgeIngredientBridge.create());
        ForgeIngredientBridge.attach(getCustomIngredient(), this);
        this.values = values.toArray(OldIngredientValue[]::new);
    }

    /** Forge: whether matching depends on the item alone, so that shapeless recipes may match by item counts. */
    public boolean isSimple() {
        return true; // client27: what Forge's Ingredient answered, for classes that extended it directly
    }

    public abstract IIngredientSerializer<? extends net.minecraft.world.item.crafting.Ingredient> getSerializer();

    /** Forge's toJson; written with the "type" of the serializer, as CraftingHelper reads it. */
    public abstract JsonElement toJson();

    /** Forge's getItems: every stack the entries list, recomputed after tags reload. */
    public ItemStack[] getItems() {
        if (itemStacks == null || checkInvalidation()) {
            markValid();
            itemStacks = Arrays.stream(values).flatMap(v -> v.universalcraft$items().stream()).distinct().toArray(ItemStack[]::new);
        }
        return itemStacks;
    }

    /** As in Forge: an empty ingredient matches only an empty stack, others any stack of a listed item. */
    @Override
    public boolean test(ItemStack stack) {
        if (stack == null) return false;
        if (isEmpty()) return stack.isEmpty();
        for (ItemStack s : getItems()) if (s.getItem() == stack.getItem()) return true;
        return false;
    }

    /**
     * Empty when it was given no entries and lists no item. Forge asked only about the entries, but the game now takes
     * "empty" to mean that nothing can ever match: it leaves a recipe with such an ingredient out of the recipe book. A
     * custom ingredient usually has no entries and works its items out from its own data, so those are asked too.
     */
    @Override
    public boolean isEmpty() {
        return values.length == 0 && items().findAny().isEmpty();
    }

    /** The game and Fabric API ask for items; these come from getItems each time, so they follow tag reloads. */
    @Override
    public Stream<Holder<Item>> items() {
        return Arrays.stream(getItems()).filter(s -> !s.isEmpty()).map(s -> s.getItem().builtInRegistryHolder()).distinct().map(h -> (Holder<Item>) h);
    }

    @Override
    public boolean acceptsItem(Holder<Item> item) {
        for (ItemStack s : getItems()) if (s.is(item)) return true;
        return false;
    }

    public IntList getStackingIds() {
        if (stackingIds == null || checkInvalidation()) {
            markValid();
            ItemStack[] items = getItems();
            stackingIds = new IntArrayList(items.length);
            for (ItemStack s : items) stackingIds.add(BuiltInRegistries.ITEM.getId(s.getItem()));
            stackingIds.sort(IntComparators.NATURAL_COMPARATOR);
        }
        return stackingIds;
    }

    /** Forge: true, after dropping the cached stacks, when tags were reloaded since they were computed. */
    public final boolean checkInvalidation() {
        int now = ForgeIngredients.invalidation();
        if (invalidationCounter != now) {
            invalidate();
            return true;
        }
        return false;
    }

    protected final void markValid() {
        invalidationCounter = ForgeIngredients.invalidation();
    }

    protected void invalidate() {
        itemStacks = null;
        stackingIds = null;
    }

    /** Forge: only the game's own ingredient class is vanilla. */
    public boolean isVanilla() {
        return false;
    }

    /** The entries given to the constructor, for UniversalCraft's own classes. */
    public final OldIngredientValue[] universalcraft$values() {
        return values;
    }
}
