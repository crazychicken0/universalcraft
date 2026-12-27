package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.20.1's PotionBrewing, whose members were all static. POTION_MIXES holds only what mods added (the game keeps its
 * own potion recipes elsewhere); CONTAINER_MIXES also holds vanilla's two, which mods read to find the ingredient.
 */
public final class T20PotionBrewing {
    private T20PotionBrewing() {
    }

    /** POTION_MIXES */
    public static final List<T20PotionMix<?>> field_8956 = new ArrayList<>();
    /** CONTAINER_MIXES */
    public static final List<T20PotionMix<?>> field_8959 = new ArrayList<>(List.of(
            new T20PotionMix<>(Items.POTION, Ingredient.of(Items.GUNPOWDER), Items.SPLASH_POTION),
            new T20PotionMix<>(Items.SPLASH_POTION, Ingredient.of(Items.DRAGON_BREATH), Items.LINGERING_POTION)));

    // 26.4 names these as Mojang did
    public static final List<T20PotionMix<?>> POTION_MIXES = field_8956;
    public static final List<T20PotionMix<?>> CONTAINER_MIXES = field_8959;

    public static void addMix(Potion from, Item ingredient, Potion to) {
        method_8074(from, ingredient, to);
    }

    public static void addContainerRecipe(Item from, Item ingredient, Item to) {
        method_8071(from, ingredient, to);
    }

    /** addMix */
    public static void method_8074(Potion from, Item ingredient, Potion to) {
        field_8956.add(new T20PotionMix<>(from, Ingredient.of(ingredient), to));
    }

    /** addContainerRecipe */
    public static void method_8071(Item from, Item ingredient, Item to) {
        field_8959.add(new T20PotionMix<>(from, Ingredient.of(ingredient), to));
    }

    /** isIngredient */
    public static boolean method_8077(ItemStack stack) {
        return T20Vanilla.isIngredient(stack) || T20Brewing.isIngredient(stack);
    }

    /** isContainerIngredient */
    public static boolean method_8079(ItemStack stack) {
        return field_8959.stream().anyMatch(mix -> mix.field_8960.test(stack));
    }

    /** isPotionIngredient */
    public static boolean method_8069(ItemStack stack) {
        return method_8077(stack) && !method_8079(stack);
    }

    /** hasMix */
    public static boolean method_8072(ItemStack input, ItemStack ingredient) {
        return !T20Vanilla.output(input, ingredient).isEmpty() || !T20Brewing.output(input, ingredient).isEmpty();
    }

    /** hasContainerMix */
    public static boolean method_8070(ItemStack input, ItemStack ingredient) {
        return field_8959.stream().anyMatch(mix -> mix.fromValue() == input.getItem() && mix.field_8960.test(ingredient));
    }

    /** hasPotionMix */
    public static boolean method_8075(ItemStack input, ItemStack ingredient) {
        return method_8072(input, ingredient) && !method_8070(input, ingredient);
    }

    /** mix(ingredient, input): the input itself when nothing applies */
    public static ItemStack method_8078(ItemStack ingredient, ItemStack input) {
        ItemStack output = T20Vanilla.output(input, ingredient);
        if (output.isEmpty()) output = T20Brewing.output(input, ingredient);
        return output.isEmpty() ? input : output;
    }
}
