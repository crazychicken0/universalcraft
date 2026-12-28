package net.minecraftforge.client.event;

import dev.universalcraft.shim.S46BookCategory;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Posted to each mod's bus when the first machine recipe book is made. UniversalCraft's book lists by recipe type: the
 * types a mod gives a category finder are what its machine's book shows. Categories (tabs) are not drawn.
 */
public class RegisterRecipeBookCategoriesEvent extends Event implements IModBusEvent {
    private final Set<RecipeType<?>> types = new LinkedHashSet<>();

    public RegisterRecipeBookCategoriesEvent() {
    }

    public void registerAggregateCategory(S46BookCategory category, List<?> others) {
    }

    public void registerBookCategories(RecipeBookType type, List<?> categories) {
    }

    public void registerRecipeCategoryFinder(RecipeType<?> type, Function<?, ?> finder) {
        types.add(type);
    }

    public Set<RecipeType<?>> types() {
        return types;
    }
}
