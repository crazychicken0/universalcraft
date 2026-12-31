package dev.universalcraft.forge;

import com.google.gson.JsonElement;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.HolderGetter;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** 26.4 copy of the 1.21.10 class: recipe serializers are records here and conditions get a holder getter provider. */
public final class ForgeConditionHooks {
    private static final StreamCodec<ByteBuf, Recipe<?>> DISABLED_STREAM = StreamCodec.of((buf, recipe) -> { }, buf -> new DisabledRecipe());
    private static boolean registered;

    private ForgeConditionHooks() {
    }

    /** A false Forge recipe condition still binds its holder, but the entry cannot craft or unlock. */
    public static Recipe<?> disabledRecipe() {
        return new DisabledRecipe();
    }

    private static final class DisabledRecipe implements Recipe<RecipeInput> {
        @Override public boolean matches(RecipeInput input, net.minecraft.world.level.Level level) { return false; }
        @Override public ItemStack assemble(RecipeInput input) { return ItemStack.EMPTY; }
        @Override public boolean isSpecial() { return true; }
        @Override public boolean showNotification() { return false; }
        @Override public String group() { return ""; }
        @Override @SuppressWarnings("rawtypes") public RecipeSerializer getSerializer() { return BuiltInRegistries.RECIPE_SERIALIZER.getValue(ForgeConditions.CONDITIONAL); }
        @Override @SuppressWarnings("rawtypes") public RecipeType getType() { return RecipeType.CRAFTING; }
        @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
        @Override public net.minecraft.world.item.crafting.RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
    }

    /** The codec of a recipe itself: 26.4's Recipe.CODEC reads a holder of one (tinkers24). */
    static com.mojang.serialization.Codec<Recipe<?>> recipeCodec() {
        return Recipe.DIRECT_CODEC;
    }

    /** Forge's condition context for a reload's listeners (tinkers24: the tags' members are not bound yet). */
    public static ICondition.IContext reloadContext(net.minecraft.core.HolderLookup.Provider lookup) {
        return context(lookup);
    }

    /** Members while 26.4 is binding a reload's tags; its holder sets are not bound yet. */
    public static <T> @Nullable java.util.Collection<net.minecraft.core.Holder<T>> pendingTagMembers(TagKey<T> key) {
        return dev.universalcraft.shim.T23PendingTags.members(key);
    }

    public static synchronized void register() {
        if (registered) return;
        // Registers the data component predicate that converted data packs name (tinkers23).
        java.util.Objects.requireNonNull(dev.universalcraft.shim.T23ItemPredicate.ANY);
        dev.universalcraft.shim.T23Arguments.register();
        @SuppressWarnings("unchecked")
        StreamCodec<RegistryFriendlyByteBuf, Recipe<?>> never = (StreamCodec<RegistryFriendlyByteBuf, Recipe<?>>) (StreamCodec<?, ?>) DISABLED_STREAM;
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ForgeConditions.CONDITIONAL, new RecipeSerializer<Recipe<?>>(ForgeConditions.CONDITIONAL_CODEC, never));
        // Without Fabric API's resource conditions the converter keeps Forge conditions as blockers.
        if (FabricLoader.getInstance().isModLoaded("fabric-resource-conditions-api-v1")) Conditions.register();
        registered = true;
    }

    private static ICondition.IContext context(@Nullable HolderGetter.Provider lookup) {
        if (lookup == null) return ICondition.IContext.TAGS_INVALID;
        return ForgeConditions.context(new Lookup(lookup));
    }

    /** Tags as the data being loaded sees them. */
    private record Lookup(HolderGetter.Provider lookup) implements ForgeConditions.TagLookup {
        @Override
        public <T> Optional<HolderSet.Named<T>> find(TagKey<T> key) {
            return ForgeConditions.find(lookup.lookup(key.registry()), key);
        }

        @Override
        public <T> java.util.Collection<net.minecraft.core.Holder<T>> members(TagKey<T> key) {
            // The lookup's holder sets are bound only after the load.
            java.util.List<net.minecraft.core.Holder<T>> pending = dev.universalcraft.shim.T23PendingTags.members(key);
            return pending != null ? pending : ForgeConditions.TagLookup.super.members(key);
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
        public boolean test(@Nullable HolderGetter.Provider lookup) {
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
        public boolean test(@Nullable HolderGetter.Provider lookup) {
            return ForgeConditions.anyPasses(alternatives, context(lookup));
        }
    }
}
