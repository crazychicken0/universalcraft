package dev.universalcraft.shim;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.IdentityHashMap;
import java.util.Map;

/** The game's RecipeSerializer record for a mod's serializer, one for the other, always the same object. */
public final class NeoRecipes {
    private static final Map<Object, Object> GAME = new IdentityHashMap<>();
    private static final Map<Object, Object> MODS = new IdentityHashMap<>();

    private NeoRecipes() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized RecipeSerializer toGame(NeoRecipeSerializer mods) {
        if (mods == null) return null;
        if (mods instanceof View view) return view.game;
        RecipeSerializer game = (RecipeSerializer) GAME.get(mods);
        if (game == null) {
            game = new RecipeSerializer(mods.codec(), mods.streamCodec());
            GAME.put(mods, game);
            MODS.put(game, mods);
        }
        return game;
    }

    /** The mod's own serializer, or for one of the game's a view of it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized NeoRecipeSerializer toMod(RecipeSerializer game) {
        if (game == null) return null;
        return (NeoRecipeSerializer) MODS.computeIfAbsent(game, g -> new View((RecipeSerializer<?>) g));
    }

    public static synchronized boolean isMods(RecipeSerializer<?> game) {
        return MODS.get(game) != null && !(MODS.get(game) instanceof View);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final class View implements NeoRecipeSerializer<Recipe<?>> {
        final RecipeSerializer game;

        View(RecipeSerializer<?> game) {
            this.game = game;
        }

        @Override
        public com.mojang.serialization.MapCodec codec() {
            return game.codec();
        }

        @Override
        public net.minecraft.network.codec.StreamCodec streamCodec() {
            return game.streamCodec();
        }
    }
}
