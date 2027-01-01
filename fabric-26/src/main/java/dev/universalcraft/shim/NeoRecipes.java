package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import dev.universalcraft.recipes26.R26Recipes;
import net.minecraft.core.HolderGetter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.stream.Stream;

/** The game's RecipeSerializer record for a mod's serializer, one for the other, always the same object. */
public final class NeoRecipes {
    private static final Map<Object, Object> GAME = new IdentityHashMap<>();
    private static final Map<Object, Object> MODS = new IdentityHashMap<>();
    private static final ScopedValue<HolderGetter.Provider> DECODING = ScopedValue.newInstance();

    private NeoRecipes() { }

    /** Old constructors run before a world is available, or while a new data pack is replacing its registries. */
    static HolderGetter.Provider registries() {
        return DECODING.isBound() ? DECODING.get() : WorldRegistries.current();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized RecipeSerializer toGame(NeoRecipeSerializer mods) {
        if (mods == null) return null;
        if (mods instanceof View view) return view.game;
        RecipeSerializer game = (RecipeSerializer) GAME.get(mods);
        if (game == null) {
            RecipeSerializer[] made = new RecipeSerializer[1];
            game = made[0] = new RecipeSerializer(deferred(mods.codec(), made), network(mods.streamCodec()));
            GAME.put(mods, game);
            MODS.put(game, mods);
        }
        return game;
    }

    private static <T extends Recipe<?>> StreamCodec<RegistryFriendlyByteBuf, T> network(StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        if (codec == null) return null;
        return StreamCodec.of(codec::encode, buf -> ScopedValue.where(DECODING, buf.registries()).call(() -> codec.decode(buf)));
    }

    /**
     * A mod's recipe may make item stacks while it is read, and items have no components yet while the game reads
     * recipe files, so it is read once they have (R26Recipes, as for old serializers).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MapCodec deferred(MapCodec codec, RecipeSerializer[] self) {
        return new MapCodec() {
            @Override
            public Stream keys(DynamicOps ops) {
                return codec.keys(ops);
            }

            @Override
            public DataResult decode(DynamicOps ops, MapLike input) {
                Identifier id = T15Serializers.current();
                if (id == null || !R26Recipes.deferring()) {
                    if (ops instanceof RegistryOps<?> registryOps) {
                        HolderGetter.Provider provider = registryOps::getter;
                        return ScopedValue.where(DECODING, provider).call(() -> codec.decode(ops, input));
                    }
                    return codec.decode(ops, input);
                }
                JsonObject json = new JsonObject();
                ((Stream<Pair>) input.entries()).forEach(e -> json.add((String) ops.getStringValue(e.getFirst()).getOrThrow(),
                        (JsonElement) ops.convertTo(JsonOps.INSTANCE, e.getSecond())));
                return DataResult.success(R26Recipes.pending(self[0], id, json));
            }

            @Override
            public RecordBuilder encode(Object value, DynamicOps ops, RecordBuilder prefix) {
                return codec.encode(value, ops, prefix);
            }
        };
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
