package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;

/**
 * recipes26: CustomRecipe as mods made before 1.20.2 extend it, for 26.4 (see the 1.21.10 copy). 26.4's CustomRecipe
 * keeps no category (it answers MISC); the old one gave the category it was made with. The old methods keep the names
 * they had in 1.20.1.
 */
public abstract class R26CustomRecipe extends CustomRecipe {
    private final Identifier id;
    private final CraftingBookCategory category;

    public R26CustomRecipe(Identifier id, CraftingBookCategory category) {
        this.id = id;
        this.category = category;
    }

    @Override
    public CraftingBookCategory category() {
        return category;
    }

    public Identifier getId() {
        return id;
    }

    public abstract boolean canCraftInDimensions(int width, int height);
}
