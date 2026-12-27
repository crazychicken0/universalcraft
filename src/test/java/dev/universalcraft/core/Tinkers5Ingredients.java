package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.universalcraft.forge.ForgeIngredients;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CompoundIngredient;
import net.minecraftforge.common.crafting.DifferenceIngredient;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

/**
 * The Forge ingredient checks. They run inside Tinkers5Test's loader, where Ingredient is not final (Fabric API opens
 * it in the game; plain JUnit does not), so this class is loaded there and only through {@link #run()}.
 */
public final class Tinkers5Ingredients {
    private Tinkers5Ingredients() { }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static Ingredient json(String text, boolean canBeEmpty) {
        return ForgeIngredients.fromJson(JsonParser.parseString(text), canBeEmpty);
    }

    /**
     * As mods write them: no entries for the constructor, the items come from the class's own data. Anonymous, since
     * test discovery would load a named class, and this one can only be loaded where Ingredient is open. Held as an
     * Object first, so that verifying this class does not load it either.
     */
    private static Ingredient listing(ItemStack... stacks) {
        Object made = new AbstractIngredient() {
            @Override
            public ItemStack[] getItems() {
                return stacks;
            }

            @Override
            public net.minecraftforge.common.crafting.IIngredientSerializer<? extends Ingredient> getSerializer() {
                return null;
            }

            @Override
            public JsonElement toJson() {
                return new JsonArray();
            }
        };
        return (Ingredient) made;
    }

    public static void run() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemStack stick = new ItemStack(Items.STICK), stone = new ItemStack(Items.STONE), dirt = new ItemStack(Items.DIRT);

        Ingredient item = json("{\"item\":\"minecraft:stick\"}", false);
        check(item.test(stick) && !item.test(stone), "an item's JSON matches that item only");

        Ingredient list = json("[{\"item\":\"minecraft:stick\"},{\"item\":\"minecraft:stone\"}]", false);
        check(list.test(stick) && list.test(stone) && !list.test(dirt), "a list matches each of its items");

        Ingredient empty = json("[]", true);
        check(empty instanceof AbstractIngredient a ? a.isEmpty() : empty.items().findAny().isEmpty(), "an allowed empty list is empty");
        boolean threw = false;
        try {
            json("[]", false);
        } catch (RuntimeException e) {
            threw = true;
        }
        check(threw, "an empty list where one is not allowed is an error");

        // The game calls an ingredient empty when nothing can match it, and leaves such a recipe out of the recipe book.
        Ingredient listing = listing(new ItemStack(Items.STICK));
        check(!listing.isEmpty() && listing.test(stick) && !listing.test(stone), "an ingredient that works its items out is not empty");
        check(listing().isEmpty(), "one that lists nothing is empty");

        Ingredient both = CompoundIngredient.of(Ingredient.of(Items.STICK), Ingredient.of(Items.STONE));
        check(both.test(stick) && both.test(stone) && !both.test(dirt), "a compound matches any child");
        DifferenceIngredient onlyStone = DifferenceIngredient.of(both, Ingredient.of(Items.STICK));
        check(!onlyStone.test(stick) && onlyStone.test(stone) && !onlyStone.test(ItemStack.EMPTY), "a difference takes the subtracted out");
        check(onlyStone.getItems().length == 1, "a difference lists what is left");

        JsonObject o = new JsonObject();
        o.addProperty("type", "forge:difference");
        JsonObject base = new JsonObject();
        base.addProperty("item", "minecraft:stick");
        JsonObject sub = new JsonObject();
        sub.addProperty("item", "minecraft:stone");
        o.add("base", base);
        o.add("subtracted", sub);
        Ingredient diff = ForgeIngredients.fromJson(o, false);
        check(diff instanceof DifferenceIngredient && diff.test(stick), "a typed JSON object finds its serializer");
        JsonElement back = ((AbstractIngredient) diff).toJson();
        check("forge:difference".equals(back.getAsJsonObject().get("type").getAsString()), "toJson names the type");
        Ingredient again = ForgeIngredients.fromJson(back, false);
        check(again.test(stick) && !again.test(stone), "toJson reads back the same");

        ItemStack named = new ItemStack(Items.STICK);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
        StrictNBTIngredient strict = StrictNBTIngredient.of(named);
        check(strict.test(named.copy()) && !strict.test(stick), "strict NBT compares the components");

        JsonArray a = new JsonArray();
        JsonObject s = new JsonObject();
        s.addProperty("item", "minecraft:stick");
        a.add(s);
        check(ForgeIngredients.fromJson(a, false).test(stick), "a one-entry list");
    }
}
