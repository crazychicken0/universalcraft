package dev.universalcraft.shim;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** The game's own brewing (1.21.10). fabric-26 has its own class of this name. */
public final class T20Vanilla {
    private T20Vanilla() {
    }

    private static PotionBrewing brewing() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("UniversalCraft: no server is running to hold the brewing recipes");
        return server.potionBrewing();
    }

    public static boolean isInput(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION) || stack.is(Items.GLASS_BOTTLE);
    }

    public static boolean isIngredient(ItemStack stack) {
        return brewing().isIngredient(stack);
    }

    /** The result, or empty. The mods' additions, which the mixin puts into the game's answers, are not counted. */
    public static ItemStack output(ItemStack input, ItemStack ingredient) {
        ItemStack output = brewing().mix(ingredient, input);
        return output == input || !T20Brewing.output(input, ingredient).isEmpty() && ItemStack.matches(output, T20Brewing.output(input, ingredient))
                ? ItemStack.EMPTY : output;
    }
}
