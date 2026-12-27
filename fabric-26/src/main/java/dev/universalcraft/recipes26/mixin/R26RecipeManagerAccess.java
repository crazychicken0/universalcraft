package dev.universalcraft.recipes26.mixin;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Collection;

/** recipes26: the RecipeManager's map, made again once old serializers' recipes are read (R26Recipes). */
@Mixin(RecipeManager.class)
public interface R26RecipeManagerAccess {
    @Mutable
    @Accessor("recipes")
    void universalcraft$setRecipes(RecipeMap recipes);

    @Mutable
    @Accessor("learnableRecipes")
    void universalcraft$setLearnableRecipes(Collection<RecipeHolder<?>> recipes);
}
