package dev.universalcraft.shim;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** The game's own brewing (26.4), which is data recipes of type minecraft:brewing. */
public final class T20Vanilla {
    private T20Vanilla() {
    }

    private static MinecraftServer server() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("UniversalCraft: no server is running to hold the brewing recipes");
        return server;
    }

    public static boolean isInput(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION) || stack.is(Items.GLASS_BOTTLE);
    }

    public static boolean isIngredient(ItemStack stack) {
        return server().getRecipeManager().propertySet(RecipePropertySet.BREWING_REAGENTS).test(stack);
    }

    /** The result, or empty. */
    public static ItemStack output(ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || ingredient.isEmpty()) return ItemStack.EMPTY;
        BrewingInput brew = new BrewingInput(input, ingredient);
        return server().getRecipeManager().getRecipeFor(RecipeType.BREWING, brew, server().overworld())
                .map(recipe -> recipe.value().assemble(brew)).orElse(ItemStack.EMPTY);
    }
}
