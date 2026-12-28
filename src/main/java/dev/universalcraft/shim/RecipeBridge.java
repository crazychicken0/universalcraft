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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Recipes as mods made before 1.20.2 use them: with a Container instead of a RecipeInput, an id of their own and a
 * serializer that reads JSON. Used by rules/tinkers3.rules, {@link OldRecipe} and {@link OldRecipeSerializer}.
 */
public final class RecipeBridge {
    private RecipeBridge() { }

    /** The id of the recipe file being read on this thread; set by OldRecipeIdMixin. */
    private static final ThreadLocal<ResourceLocation> READING = new ThreadLocal<>();

    public static void reading(ResourceLocation id) { READING.set(id); }

    // ---- Containers and inputs ----

    /** The container an old recipe expects for what the game passes it. */
    public static Container container(RecipeInput input) {
        if (input instanceof RecipeViews.ContainerInput c) return c.container();
        if (input instanceof CraftingInput c) return new RecipeViews.CraftingView(c);
        if ((Object) input instanceof net.minecraftforge.items.wrapper.RecipeWrapper w) return w; // client27: both on 26.4
        return new RecipeViews.InputView(input);
    }

    /** The input a recipe of today expects for an old container. */
    public static RecipeInput input(Recipe<?> r, Container c) {
        if (c instanceof RecipeViews.InputView v) return v.input();
        if (c instanceof net.minecraftforge.items.wrapper.RecipeWrapper w && (Object) w instanceof RecipeInput i) return i; // client27: both on 26.4
        if (r instanceof CraftingRecipe) {
            if (c instanceof CraftingContainer grid) return grid.asCraftInput();
            throw new IllegalArgumentException("a crafting recipe was given " + c.getClass().getName() + ", which is not a crafting grid");
        }
        if (r instanceof SingleItemRecipe) return new SingleRecipeInput(c.getItem(0));
        if (r instanceof SmithingRecipe) return new SmithingRecipeInput(c.getItem(0), c.getItem(1), c.getItem(2));
        return new RecipeViews.ContainerInput(c);
    }

    /** The registries in the form the old methods took. */
    public static RegistryAccess access(HolderLookup.Provider registries) {
        return registries instanceof RegistryAccess r ? r : WorldRegistries.current();
    }

    /** The registries of the running game, where the game no longer passes any. */
    public static RegistryAccess anyAccess() {
        return WorldRegistries.current();
    }

    // ---- Calls on any recipe ----

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean matches(Recipe r, Container c, Level level) {
        return r instanceof OldRecipe o ? OldRecipe.oldMatches(o, c, level) : r.matches(input(r, c), level);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ItemStack assemble(Recipe r, Container c, RegistryAccess registries) {
        return r instanceof OldRecipe o ? OldRecipe.oldAssemble(o, c, registries) : RecipeCalls.assemble(r, input(r, c), registries);
    }

    public static ItemStack resultItem(Recipe<?> r, RegistryAccess registries) {
        if (r instanceof T14ShapedRecipe s) return T14ShapedRecipe.oldResult(s); // tinkers14: 26.4's copy is no OldRecipe
        return r instanceof OldRecipe o ? OldRecipe.oldResult(o, registries) : WorldMore.resultItem(r, registries);
    }

    public static NonNullList<Ingredient> ingredients(Recipe<?> r) {
        if (r instanceof T14ShapedRecipe s) return T14ShapedRecipe.ingredientsOf(s);
        return r instanceof OldRecipe o ? OldRecipe.oldIngredients(o) : WorldMore.ingredients(r);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static NonNullList<ItemStack> remaining(Recipe r, Container c) {
        if (r instanceof OldRecipe o) return OldRecipe.oldRemaining(o, c);
        if (r instanceof CraftingRecipe cr) return cr.getRemainingItems((CraftingInput) input(r, c));
        throw new UnsupportedOperationException(r.getClass().getName() + " has no remaining items since 1.21.2");
    }

    /** canCraftInDimensions, for recipes whose answer is known. */
    public static boolean fits(Recipe<?> r, int width, int height) {
        if (r instanceof T14ShapedRecipe s) return T14ShapedRecipe.fitsOf(s, width, height);
        if (r instanceof OldRecipe o) return OldRecipe.oldFits(o, width, height);
        if (r instanceof ShapedRecipe s) return s.getWidth() <= width && s.getHeight() <= height;
        if (r instanceof ShapelessRecipe s) return s.placementInfo().ingredients().size() <= width * height;
        throw new UnsupportedOperationException(r.getClass().getName() + " no longer says which grids it fits");
    }

    /** getId: an old recipe knows it; any other is looked up among the server's recipes. */
    public static ResourceLocation id(Recipe<?> r) {
        if (r instanceof T14ShapedRecipe s) return T14ShapedRecipe.idOf(s);
        if (r instanceof OldRecipe o) return OldRecipe.oldId(o);
        // the running server, also the one inside a client; the game instance there is the client, not the server
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() != net.fabricmc.api.EnvType.CLIENT) {
            throw new UnsupportedOperationException("there is no server to ask for the id of a recipe of today");
        }
        RecipeManager m = server != null ? server.getRecipeManager() : ClientRecipes.current();
        for (RecipeHolder<?> h : m.getRecipes()) if (h.value() == r) return h.id().location();
        throw new IllegalStateException("the recipe " + r + " is not loaded, so it has no id");
    }

    // ---- RecipeManager as before 1.20.2: recipes without holders, matched against containers ----

    public static Optional recipeFor(RecipeManager m, RecipeType type, Container c, Level level) {
        for (Object h : WorldMore.allFor(m, type)) {
            Recipe<?> r = ((RecipeHolder<?>) h).value();
            if (matches(r, c, level)) return Optional.of(r);
        }
        return Optional.empty();
    }

    public static List allMatching(RecipeManager m, RecipeType type, Container c, Level level) {
        List<Recipe<?>> out = new ArrayList<>();
        for (Object h : WorldMore.allFor(m, type)) {
            Recipe<?> r = ((RecipeHolder<?>) h).value();
            if (matches(r, c, level)) out.add(r);
        }
        return out;
    }

    public static Map byType(RecipeManager m, RecipeType type) {
        Map<ResourceLocation, Recipe<?>> out = new LinkedHashMap<>();
        for (Object h : WorldMore.allFor(m, type)) out.put(((RecipeHolder<?>) h).id().location(), ((RecipeHolder<?>) h).value());
        return out;
    }

    public static Stream<ResourceLocation> ids(RecipeManager m) {
        return m.getRecipes().stream().map(h -> h.id().location());
    }

    // ---- Serializers ----

    public static Recipe<?> fromJson(RecipeSerializer<?> s, ResourceLocation id, JsonObject json) {
        if (s instanceof OldRecipeSerializer<?> o) return OldRecipeSerializer.oldFromJson(o, id, json);
        if (s == RecipeSerializer.SHAPED_RECIPE) return T15ShapedFormat.read(id, json); // tinkers15: mods pass 1.20.1's JSON
        if (s == RecipeSerializer.SHAPELESS_RECIPE) return T15Shapeless.read(id, json);
        DynamicOps<JsonElement> ops = WorldRegistries.current().createSerializationContext(JsonOps.INSTANCE);
        return s.codec().codec().parse(ops, json).getOrThrow(JsonParseException::new);
    }

    public static Recipe<?> fromNetwork(RecipeSerializer<?> s, ResourceLocation id, FriendlyByteBuf buf) {
        if (s instanceof OldRecipeSerializer<?> o) return OldRecipeSerializer.oldFromNetwork(o, id, buf);
        if (s == RecipeSerializer.SHAPED_RECIPE) return T15ShapedFormat.readNet(id, buf); // tinkers15: keeps the id
        if (s == RecipeSerializer.SHAPELESS_RECIPE) return T15Shapeless.readNet(id, buf);
        return s.streamCodec().decode(registryBuf(buf));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void toNetwork(RecipeSerializer s, FriendlyByteBuf buf, Recipe<?> recipe) {
        if (s instanceof OldRecipeSerializer<?> o) OldRecipeSerializer.oldToNetwork(o, buf, recipe);
        else if (s == RecipeSerializer.SHAPED_RECIPE && recipe instanceof ShapedRecipe shaped) T15ShapedFormat.writeNet(buf, shaped);
        else if (s == RecipeSerializer.SHAPELESS_RECIPE && recipe instanceof ShapelessRecipe shapeless) T15Shapeless.writeNet(buf, shapeless);
        else s.streamCodec().encode(registryBuf(buf), recipe);
    }

    private static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, WorldRegistries.current());
    }

    private static final Map<OldRecipeSerializer<?>, MapCodec<?>> CODECS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<OldRecipeSerializer<?>, StreamCodec<?, ?>> STREAMS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Reads the JSON of a recipe file with fromJson, given the id of the file being read. Writing is not possible. */
    @SuppressWarnings("unchecked")
    public static <T extends Recipe<?>> MapCodec<T> codec(OldRecipeSerializer<T> s) {
        return (MapCodec<T>) CODECS.computeIfAbsent(s, k -> new MapCodec<T>() {
            @Override
            public <X> Stream<X> keys(DynamicOps<X> ops) {
                return Stream.empty();
            }

            @Override
            public <X> DataResult<T> decode(DynamicOps<X> ops, MapLike<X> input) {
                ResourceLocation id = READING.get();
                if (id == null) return DataResult.error(() -> "an old recipe serializer needs the recipe's id, which is only known while recipe files are read");
                JsonObject json = new JsonObject();
                for (var e : (Iterable<com.mojang.datafixers.util.Pair<X, X>>) input.entries()::iterator) {
                    DataResult<String> key = ops.getStringValue(e.getFirst());
                    if (key.isError()) return DataResult.error(() -> "a recipe key that is not a string");
                    json.add(key.getOrThrow(), ops.convertTo(JsonOps.INSTANCE, e.getSecond()));
                }
                try {
                    T recipe = (T) OldRecipeSerializer.oldFromJson(s, id, json);
                    return recipe == null ? DataResult.error(() -> "the serializer skipped the recipe " + id) : DataResult.success(recipe);
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "recipe " + id + ": " + e.getMessage());
                }
            }

            @Override
            public <X> RecordBuilder<X> encode(T input, DynamicOps<X> ops, RecordBuilder<X> prefix) {
                return prefix.withErrorsFrom(DataResult.error(() -> "recipes of old serializers cannot be written as data"));
            }
        });
    }

    /** Writes the recipe's id, then what toNetwork writes; reads them back with fromNetwork. */
    @SuppressWarnings("unchecked")
    public static <T extends Recipe<?>> StreamCodec<RegistryFriendlyByteBuf, T> streamCodec(OldRecipeSerializer<T> s) {
        return (StreamCodec<RegistryFriendlyByteBuf, T>) STREAMS.computeIfAbsent(s, k -> StreamCodec.<RegistryFriendlyByteBuf, T>of(
                (buf, recipe) -> {
                    buf.writeResourceLocation(id(recipe));
                    OldRecipeSerializer.oldToNetwork(s, buf, recipe);
                },
                buf -> (T) OldRecipeSerializer.oldFromNetwork(s, buf.readResourceLocation(), buf)));
    }
}
