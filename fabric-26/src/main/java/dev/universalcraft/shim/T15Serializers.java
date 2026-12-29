package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * tinkers15 (26.4 only): old recipe serializers ({@link OldRecipeSerializer}) and the game's RecipeSerializer records,
 * one for the other. An old serializer becomes a record whose MapCodec hands the recipe file's JSON to its fromJson
 * with the id of the file (T15RecipeIdMixin tells it), and whose StreamCodec writes the recipe's id and then what
 * toNetwork writes. A record of the game's seen as an old serializer reads with its codec, except the shaped
 * and shapeless recipes', which read 1.20.1's JSON as 1.20.1's did ({@link T15ShapedFormat}, {@link T15Shapeless}). Each object maps to one other, always
 * the same, so registries and identity checks agree.
 */
public final class T15Serializers {
    private T15Serializers() { }

    private static final ThreadLocal<Identifier> READING = new ThreadLocal<>();
    private static final ThreadLocal<RegistryOps<?>> OPS = new ThreadLocal<>();
    private static final Map<Object, Object> GAME = new IdentityHashMap<>();
    private static final Map<Object, Object> OLD = new IdentityHashMap<>();

    /** The id of the registry element being read on this thread, or null when done (T15RecipeIdMixin). */
    public static void reading(Identifier id) {
        READING.set(id);
    }

    static Identifier current() {
        return READING.get();
    }

    /** The game's record for an old serializer. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static RecipeSerializer toGame(OldRecipeSerializer s) {
        if (s == null) return null;
        if (s instanceof GameView v) return v.game;
        synchronized (GAME) {
            RecipeSerializer g = (RecipeSerializer) GAME.get(s);
            if (g == null) {
                g = new RecipeSerializer(codec(s), streamCodec(s));
                GAME.put(s, g);
                OLD.put(g, s);
            }
            return g;
        }
    }

    /** The old serializer for one of the game's records: the mod's own if it made the record, else a view of it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static OldRecipeSerializer toOld(RecipeSerializer g) {
        if (g == null) return null;
        synchronized (GAME) {
            OldRecipeSerializer o = (OldRecipeSerializer) OLD.get(g);
            if (o == null) {
                o = new GameView(g);
                OLD.put(g, o);
            }
            return o;
        }
    }

    /** Whether this record stands for a mod's old serializer. */
    public static boolean isOld(Object game) {
        synchronized (GAME) {
            return OLD.get(game) instanceof OldRecipeSerializer<?> o && !(o instanceof GameView);
        }
    }

    // ---- The record of an old serializer ----

    private static <T extends Recipe<?>> MapCodec<T> codec(OldRecipeSerializer<T> s) {
        return new MapCodec<T>() {
            @Override
            public <X> Stream<X> keys(DynamicOps<X> ops) {
                return Stream.empty();
            }

            @Override
            public <X> DataResult<T> decode(DynamicOps<X> ops, MapLike<X> input) {
                Identifier id = READING.get();
                if (id == null) return DataResult.error(() -> "an old recipe serializer needs the recipe's id, which is only known while recipe files are read");
                JsonObject json = new JsonObject();
                for (var e : (Iterable<com.mojang.datafixers.util.Pair<X, X>>) input.entries()::iterator) {
                    DataResult<String> key = ops.getStringValue(e.getFirst());
                    if (key.isError()) return DataResult.error(() -> "a recipe key that is not a string");
                    json.add(key.getOrThrow(), ops.convertTo(JsonOps.INSTANCE, e.getSecond()));
                }
                // recipes26: item components are not bound while recipe files are read; read it then (R26Recipes)
                if (dev.universalcraft.recipes26.R26Recipes.deferring()) return DataResult.success((T) dev.universalcraft.recipes26.R26Recipes.pending(toGame(s), id, json));
                RegistryOps<?> outer = OPS.get();
                if (ops instanceof RegistryOps<?> r) OPS.set(r);
                try {
                    T recipe = s.fromJson(id, json);
                    if (recipe == null) return DataResult.error(() -> "the serializer skipped the recipe " + id);
                    read(recipe, id);
                    return DataResult.success(recipe);
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "recipe " + id + ": " + e);
                } finally {
                    OPS.set(outer);
                }
            }

            @Override
            public <X> RecordBuilder<X> encode(T input, DynamicOps<X> ops, RecordBuilder<X> prefix) {
                return prefix.withErrorsFrom(DataResult.error(() -> "recipes of old serializers cannot be written as data"));
            }

            @Override
            public String toString() {
                return "OldRecipeSerializer[" + s + "]";
            }
        };
    }

    private static <T extends Recipe<?>> StreamCodec<RegistryFriendlyByteBuf, T> streamCodec(OldRecipeSerializer<T> s) {
        return StreamCodec.of((buf, recipe) -> {
            buf.writeIdentifier(idOf(recipe));
            s.toNetwork(buf, recipe);
        }, buf -> {
            Identifier id = buf.readIdentifier();
            T recipe = s.fromNetwork(id, buf);
            read(recipe, id);
            return recipe;
        });
    }

    /** The id each recipe of an old serializer was read under, by the recipe itself (weak keys compare identity). */
    private static final java.util.Map<Recipe<?>, Identifier> IDS = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /** Notes the id an old serializer's recipe was read under. */
    public static void read(Recipe<?> recipe, Identifier id) {
        IDS.put(recipe, id);
    }

    /** The id of an old serializer's recipe. */
    static Identifier idOf(Recipe<?> recipe) {
        if (recipe instanceof T14ShapedRecipe s) return s.getId();
        if (recipe instanceof OldRecipe<?> o) return o.getId();
        // one that builds on a recipe class of the game's was given its id and has nowhere to keep it
        Identifier id = IDS.get(recipe);
        if (id != null) return id;
        throw new IllegalStateException("the recipe " + recipe + " carries no id of its own");
    }

    // ---- A record of the game's as an old serializer ----

    /** The ops of the recipe being read, for a mod's serializer that reads part of it with the game's. */
    private static DynamicOps<JsonElement> jsonOps() {
        RegistryOps<?> r = OPS.get();
        return r != null ? r.withParent(JsonOps.INSTANCE) : WorldRegistries.current().createSerializationContext(JsonOps.INSTANCE);
    }

    private static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, WorldRegistries.current());
    }

    static final class GameView implements OldRecipeSerializer<Recipe<?>> {
        final RecipeSerializer<?> game;

        GameView(RecipeSerializer<?> game) {
            this.game = game;
        }

        private boolean shaped() {
            return game == ShapedRecipe.SERIALIZER;
        }

        @Override
        public Recipe<?> fromJson(Identifier id, JsonObject json) {
            if (shaped()) return T15ShapedFormat.read(id, json);
            if (game == ShapelessRecipe.SERIALIZER) return T15Shapeless.read(id, json);
            return game.codec().codec().parse(jsonOps(), json).getOrThrow(JsonParseException::new);
        }

        @Override
        public Recipe<?> fromNetwork(Identifier id, FriendlyByteBuf buf) {
            if (shaped()) return T15ShapedFormat.readNet(id, buf);
            if (game == ShapelessRecipe.SERIALIZER) return T15Shapeless.readNet(id, buf);
            return game.streamCodec().decode(registryBuf(buf));
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void toNetwork(FriendlyByteBuf buf, Recipe<?> recipe) {
            if (shaped() && recipe instanceof ShapedRecipe s) T15ShapedFormat.writeNet(buf, s);
            else if (game == ShapelessRecipe.SERIALIZER && recipe instanceof ShapelessRecipe s) T15Shapeless.writeNet(buf, s);
            else ((StreamCodec) game.streamCodec()).encode(registryBuf(buf), recipe);
        }

        @Override
        public String toString() {
            return "OldRecipeSerializer view of " + game;
        }
    }
}
