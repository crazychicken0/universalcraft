package dev.universalcraft.render.mixin.client;

import net.minecraft.client.gui.components.toasts.RecipeToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(RecipeToast.class)
public interface RecipeToastAccess {
    @Accessor("recipeItems")
    List<?> universalcraft$recipeItems();
}
