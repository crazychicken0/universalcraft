package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/** recipes26 (26.4 only): results of the old cooking recipes as 26.4's templates (see R26SmeltingRecipe). */
final class R26Cooking26 {
    private R26Cooking26() { }

    /** The template of a result, or null for an empty one (which a template cannot be). */
    static ItemStackTemplate template(ItemStack result) {
        return result == null || result.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(result);
    }
}
