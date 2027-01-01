// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package dev.universalcraft.forge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Forge's data-loading conditions while this game loads data packs. The converter moves a recipe's or advancement's
 * "conditions" into Fabric API's "fabric:load_conditions" as {"condition": "universalcraft:forge", "conditions": [...]},
 * so Fabric skips the file exactly where Forge would; a "forge:conditional" recipe gets a guard that some alternative
 * passes, and its serializer here reads the first alternative that passes, as Forge's does. Tags are those being loaded
 * with the data, as in Forge.
 */
public final class ForgeConditions {
    public static final ResourceLocation CONDITIONAL = ResourceLocation.fromNamespaceAndPath("forge", "conditional");
    public static final ResourceLocation TOP = ResourceLocation.fromNamespaceAndPath("universalcraft", "forge");
    public static final ResourceLocation ANY = ResourceLocation.fromNamespaceAndPath("universalcraft", "forge_any");

    /** Finds a tag as loaded for the data being read. */
    public interface TagLookup {
        <T> Optional<HolderSet.Named<T>> find(TagKey<T> key);

        /** What is in a tag: none when there is no such tag. */
        default <T> Collection<Holder<T>> members(TagKey<T> key) {
            return find(key).<Collection<Holder<T>>>map(set -> set.stream().toList()).orElse(List.of());
        }
    }

    private ForgeConditions() {
    }

    /** A Forge condition context over the tags a lookup sees. Listing a whole registry's tags is not possible here. */
    public static ICondition.IContext context(TagLookup lookup) {
        return new ICondition.IContext() {
            @Override
            public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
                return lookup.members(key);
            }

            @Override
            public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) {
                throw new UnsupportedOperationException("Listing all tags of " + registry.location() + " in a Forge condition is not supported here");
            }
        };
    }

    /** Tags through a registry-aware reader, as the game's data loading uses; without one, tags may not be used. */
    public static ICondition.IContext context(DynamicOps<?> ops) {
        if (!(ops instanceof RegistryOps<?> registryOps)) return ICondition.IContext.TAGS_INVALID;
        return context(new TagLookup() {
            @Override
            public <T> Optional<HolderSet.Named<T>> find(TagKey<T> key) {
                return ForgeConditions.find(registryOps.<T>getter(key.registry()), key);
            }

            @Override
            public <T> Collection<Holder<T>> members(TagKey<T> key) {
                Collection<Holder<T>> pending = ForgeConditionHooks.pendingTagMembers(key);
                return pending != null ? pending : TagLookup.super.members(key);
            }
        });
    }

    /** Whether Forge conditions, a list or a single one, all pass. */
    public static boolean test(JsonElement conditions, ICondition.IContext context) {
        try {
            if (conditions.isJsonArray()) {
                return CraftingHelper.processConditions(conditions.getAsJsonArray(), context);
            }
            if (conditions.isJsonObject()) {
                return CraftingHelper.getCondition(conditions.getAsJsonObject()).test(context);
            }
            throw new JsonSyntaxException("Conditions must be an array of JsonObjects");
        } catch (JsonSyntaxException e) {
            // A converted mod can have conditions owned by another mod that is not present on this loader.
            if (e.getMessage() != null && e.getMessage().startsWith("Unknown condition type:")) return false;
            throw e;
        }
    }

    /** Whether at least one of several lists of Forge conditions passes. */
    public static boolean anyPasses(JsonElement alternatives, ICondition.IContext context) {
        for (JsonElement conditions : alternatives.getAsJsonArray()) {
            if (test(conditions, context)) return true;
        }
        return false;
    }

    /** Reads a JSON field of a Fabric condition as plain JSON. */
    public static MapCodec<JsonElement> jsonField(String name) {
        return Codec.PASSTHROUGH.<JsonElement>xmap(d -> d.convert(JsonOps.INSTANCE).getValue(), j -> new Dynamic<>(JsonOps.INSTANCE, j)).fieldOf(name);
    }

    /** "forge:conditional": the recipe of the first entry whose conditions pass. Decoding only, as data packs need. */
    public static final MapCodec<Recipe<?>> CONDITIONAL_CODEC = new MapCodec<>() {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of(ops.createString("recipes"));
        }

        @Override
        public <T> DataResult<Recipe<?>> decode(DynamicOps<T> ops, MapLike<T> input) {
            T recipes = input.get("recipes");
            if (recipes == null) return DataResult.error(() -> "forge:conditional needs \"recipes\"");
            ICondition.IContext context = context(ops);
            for (Dynamic<T> entry : new Dynamic<>(ops, recipes).asList(Function.identity())) {
                JsonElement conditions = entry.get("conditions").result().map(d -> d.convert(JsonOps.INSTANCE).getValue()).orElse(new JsonArray());
                boolean passes;
                try {
                    passes = test(conditions, context);
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "forge:conditional: " + e.getMessage());
                }
                if (!passes) continue;
                Optional<Dynamic<T>> recipe = entry.get("recipe").result();
                if (recipe.isEmpty()) return DataResult.error(() -> "forge:conditional entry without \"recipe\"");
                return ForgeConditionHooks.recipeCodec().parse(ops, recipe.get().getValue());
            }
            return DataResult.success(ForgeConditionHooks.disabledRecipe());
        }

        @Override
        public <T> RecordBuilder<T> encode(Recipe<?> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            return prefix.withErrorsFrom(DataResult.error(() -> "forge:conditional is read from data packs only; the recipe read keeps its own type"));
        }
    };

    /**
     * Never used: a recipe read through forge:conditional is the inner recipe and names its own serializer, so nothing
     * sends a recipe with this one. Should anything try, it fails loudly.
     */
    public static final StreamCodec<ByteBuf, Recipe<?>> NO_STREAM = StreamCodec.of(
            (buf, recipe) -> { throw new UnsupportedOperationException("forge:conditional recipes are never sent"); },
            buf -> { throw new UnsupportedOperationException("forge:conditional recipes are never received"); });

    /** The tags of a registry, for {@link TagLookup} users that hold a holder getter. */
    public static <T> Optional<HolderSet.Named<T>> find(Optional<? extends HolderGetter<T>> getter, TagKey<T> key) {
        return getter.flatMap(g -> g.get(key));
    }
}
