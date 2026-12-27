package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.HashSet;
import java.util.Set;

/**
 * The animals' food lists of 1.20.1, which mods add to (Chicken.FOOD_ITEMS, Pig.FOOD_ITEMS, Cat.TEMPT_INGREDIENT, Parrot.TAME_FOOD). The game
 * asks item tags now; what a mod puts here is accepted as well (C27AnimalFoodMixin, C27ParrotFoodMixin).
 */
public final class C27Animals {
    private static Ingredient chicken;
    private static Ingredient pig;
    private static Ingredient cat;
    private static final Set<Item> PARROT = new HashSet<>();

    private static final Set<Item> VILLAGER = new HashSet<>();

    private C27Animals() {
    }

    public static Ingredient chickenFood() {
        return chicken != null ? chicken : Ingredient.of(Items.WHEAT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS,
                Items.BEETROOT_SEEDS, Items.TORCHFLOWER_SEEDS, Items.PITCHER_POD);
    }

    public static void setChickenFood(Ingredient food) {
        chicken = food;
    }

    public static Ingredient pigFood() {
        return pig != null ? pig : Ingredient.of(Items.CARROT, Items.POTATO, Items.BEETROOT);
    }

    public static void setPigFood(Ingredient food) {
        pig = food;
    }

    public static Ingredient catFood() {
        return cat != null ? cat : Ingredient.of(Items.COD, Items.SALMON);
    }

    public static void setCatFood(Ingredient food) {
        cat = food;
    }

    public static boolean addedCatFood(net.minecraft.world.item.ItemStack stack) {
        return cat != null && cat.test(stack);
    }

    /** Only what mods added; the game's own parrot food stays in its tag. */
    public static Set<Item> parrotFood() {
        return PARROT;
    }

    /** Villager.WANTED_ITEMS: what a mod adds is picked up too (C27VillagerItemsMixin). Only what mods added. */
    public static Set<Item> villagerItems() {
        return VILLAGER;
    }

    public static void setVillagerItems(Set<Item> items) {
        if (items == VILLAGER) return;
        VILLAGER.clear();
        VILLAGER.addAll(items);
    }

    public static boolean addedChickenFood(net.minecraft.world.item.ItemStack stack) {
        return chicken != null && chicken.test(stack);
    }

    public static boolean addedPigFood(net.minecraft.world.item.ItemStack stack) {
        return pig != null && pig.test(stack);
    }
}