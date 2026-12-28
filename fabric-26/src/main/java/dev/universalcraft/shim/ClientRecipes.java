package dev.universalcraft.shim;

import com.mojang.serialization.Lifecycle;
import net.fabricmc.fabric.api.recipe.v1.FabricRecipeAccess;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.stream.Stream;

/**
 * The recipes of a client that joined a server elsewhere: the ones the server sends
 * ({@code dev.universalcraft.join.RecipeSharing}), as the recipe manager that 1.20.1 code asks its level for.
 */
public final class ClientRecipes {
    private static SynchronizedRecipes from;
    private static RecipeManager manager;

    private ClientRecipes() { }

    public static synchronized RecipeManager current() {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null) {
            throw new UnsupportedOperationException("there are no recipes outside a world");
        }
        SynchronizedRecipes sent = ((FabricRecipeAccess) game.level.recipeAccess()).getSynchronizedRecipes();
        if (sent != from) {
            MappedRegistry<Recipe<?>> registry = new MappedRegistry<>(Registries.RECIPE, Lifecycle.stable());
            for (RecipeHolder<?> holder : sent.recipes()) {
                Registry.register(registry, holder.id(), holder.value());
            }
            registry.freeze();
            manager = new RecipeManager(HolderLookup.Provider.create(Stream.of(registry)));
            from = sent;
        }
        return manager;
    }
}
