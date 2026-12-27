package dev.universalcraft.forge;

import com.google.gson.JsonElement;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Where {@link ForgeConditions} meets this game and Fabric API; fabric-26 has its own copy for 26.4. */
public final class ForgeConditionHooks {
    private ForgeConditionHooks() {
    }

    /** The codec of a recipe itself; 26.4 names it differently (tinkers24). */
    static com.mojang.serialization.Codec<net.minecraft.world.item.crafting.Recipe<?>> recipeCodec() {
        return net.minecraft.world.item.crafting.Recipe.CODEC;
    }

    /** Forge's condition context for a reload's listeners. */
    public static ICondition.IContext reloadContext(net.minecraft.core.HolderLookup.Provider lookup) {
        return ForgeConditions.context(new ForgeConditions.TagLookup() {
            @Override
            public <T> java.util.Optional<net.minecraft.core.HolderSet.Named<T>> find(net.minecraft.tags.TagKey<T> key) {
                java.util.Optional<? extends net.minecraft.core.HolderGetter<T>> getter = lookup.lookup(key.registry());
                return ForgeConditions.find(getter, key);
            }
        });
    }

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ForgeConditions.CONDITIONAL, new RecipeSerializer<Recipe<?>>() {
            @Override
            public MapCodec<Recipe<?>> codec() {
                return ForgeConditions.CONDITIONAL_CODEC;
            }

            @Override
            @SuppressWarnings("unchecked")
            public StreamCodec<RegistryFriendlyByteBuf, Recipe<?>> streamCodec() {
                return (StreamCodec<RegistryFriendlyByteBuf, Recipe<?>>) (StreamCodec<?, ?>) ForgeConditions.NO_STREAM;
            }
        });
        // Without Fabric API's resource conditions the converter keeps Forge conditions as blockers.
        if (FabricLoader.getInstance().isModLoaded("fabric-resource-conditions-api-v1")) Conditions.register();
    }

    private static ICondition.IContext context(@Nullable RegistryOps.RegistryInfoLookup lookup) {
        if (lookup == null) return ICondition.IContext.TAGS_INVALID;
        return ForgeConditions.context(new Lookup(lookup));
    }

    /** Tags as the data being loaded sees them. */
    private record Lookup(RegistryOps.RegistryInfoLookup lookup) implements ForgeConditions.TagLookup {
        @Override
        public <T> Optional<HolderSet.Named<T>> find(TagKey<T> key) {
            return ForgeConditions.find(lookup.lookup(key.registry()).map(RegistryOps.RegistryInfo::getter), key);
        }
    }

    /** Kept apart so nothing loads Fabric API's classes when it is absent. */
    static final class Conditions {
        static void register() {
            ResourceConditions.register(Forge.TYPE);
            ResourceConditions.register(AnyOf.TYPE);
        }
    }

    /** A file's Forge "conditions", all of which must pass. */
    public record Forge(JsonElement conditions) implements ResourceCondition {
        static final ResourceConditionType<Forge> TYPE = ResourceConditionType.create(ForgeConditions.TOP,
                ForgeConditions.jsonField("conditions").xmap(Forge::new, Forge::conditions));

        @Override
        public ResourceConditionType<?> getType() {
            return TYPE;
        }

        @Override
        public boolean test(@Nullable RegistryOps.RegistryInfoLookup lookup) {
            return ForgeConditions.test(conditions, context(lookup));
        }
    }

    /** The alternatives of a forge:conditional recipe, at least one of which must pass. */
    public record AnyOf(JsonElement alternatives) implements ResourceCondition {
        static final ResourceConditionType<AnyOf> TYPE = ResourceConditionType.create(ForgeConditions.ANY,
                ForgeConditions.jsonField("alternatives").xmap(AnyOf::new, AnyOf::alternatives));

        @Override
        public ResourceConditionType<?> getType() {
            return TYPE;
        }

        @Override
        public boolean test(@Nullable RegistryOps.RegistryInfoLookup lookup) {
            return ForgeConditions.anyPasses(alternatives, context(lookup));
        }
    }
}
