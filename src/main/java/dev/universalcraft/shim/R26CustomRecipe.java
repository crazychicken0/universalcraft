package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;

/**
 * recipes26: CustomRecipe as mods made before 1.20.2 extend it (Tinkers' overslime, modifier repair and repair kit
 * recipes; rule "&lt;1.20.2 extend" in recipes26.rules): the old constructor (id, category) and getId. Their crafting
 * methods are covered by tinkers3's CraftingRecipe rules. canCraftInDimensions was abstract in 1.20.1 and is here, so
 * calls on such a recipe reach the mod's own answer. Old methods carry their intermediary names. 26.4 has its own copy.
 */
public abstract class R26CustomRecipe extends CustomRecipe {
    private final ResourceLocation id;

    public R26CustomRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(category);
        this.id = id;
    }

    /** getId */
    public ResourceLocation method_8114() {
        return id;
    }

    /** canCraftInDimensions(int, int) */
    public abstract boolean method_8113(int width, int height);
}
