package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.crafting.Recipe;

/** tinkers24, 26.4: members of recipes that changed their meaning under the same name. */
public final class T24Recipes26 {
    private T24Recipes26() { }

    /** Recipe.CODEC as it was before 26.3: reads the recipe itself. */
    public static Codec<Recipe<?>> codec() {
        return Recipe.DIRECT_CODEC;
    }
}
