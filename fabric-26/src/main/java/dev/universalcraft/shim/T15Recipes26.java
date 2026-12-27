package dev.universalcraft.shim;

import net.minecraft.core.RegistryAccess;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.List;

/**
 * tinkers15 (26.4 only): Recipe.getResultItem(RegistryAccess) on 26.4 (tinkers15-26.rules), where RecipeBridge's
 * 1.21.10 answer does not port. An old recipe gives its own result; the game's give the first result their recipe book
 * display shows, as on 1.21.10 (WorldMore.resultItem).
 */
public final class T15Recipes26 {
    private T15Recipes26() { }

    public static ItemStack resultItem(Recipe<?> r, RegistryAccess registries) {
        if (r instanceof T14ShapedRecipe s) return T14ShapedRecipe.oldResult(s);
        if (r instanceof OldRecipe<?> o) return o.getResultItem(registries);
        List<RecipeDisplay> shown = r.display();
        if (shown.isEmpty()) return ItemStack.EMPTY;
        return shown.get(0).result().resolveForFirstStack(ContextMap.builder().set(SlotDisplayContext.REGISTRIES, registries).build());
    }
}
