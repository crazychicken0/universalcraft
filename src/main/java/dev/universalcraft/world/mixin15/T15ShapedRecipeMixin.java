package dev.universalcraft.world.mixin15;

import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.common.crafting.IShapedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** tinkers15: the game's shaped recipe is Forge's IShapedRecipe, as Forge patched it to be: its size is the pattern's. */
@Mixin(ShapedRecipe.class)
abstract class T15ShapedRecipeMixin implements IShapedRecipe<CraftingInput> {
    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract int getHeight();

    @Override
    public int getRecipeWidth() {
        return getWidth();
    }

    @Override
    public int getRecipeHeight() {
        return getHeight();
    }
}
