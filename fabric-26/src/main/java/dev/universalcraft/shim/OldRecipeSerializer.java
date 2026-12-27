package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.BannerDuplicateRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.BookCloningRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.DecoratedPotRecipe;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import net.minecraft.world.item.crafting.FireworkStarFadeRecipe;
import net.minecraft.world.item.crafting.FireworkStarRecipe;
import net.minecraft.world.item.crafting.MapExtendingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShieldDecorationRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

/**
 * tinkers15: the interface RecipeSerializer as it was before 1.20.2, on 26.4. There RecipeSerializer is a final record
 * of a MapCodec and a StreamCodec, so mods can no longer implement it: every use of RecipeSerializer in such a mod
 * becomes this interface (rule "&lt;1.20.2:forge class" in tinkers15-26.rules), and {@link T15Serializers} turns one
 * into the game's record and back where the two meet (Recipe.getSerializer, the Forge layer's registries). The game's
 * own serializers are seen through {@link T15Serializers#toOld}, which reads the old JSON where 1.20.1 did
 * (the shaped recipe's). The old methods keep the names they had in 1.20.1.
 *
 * <p>The static fields are 1.20.1's for the game's serializers that 26.4 still has under another name; those without
 * a counterpart here (armour dye, map cloning, tipped arrow, shulker box colouring, suspicious stew) are left out and
 * reported.
 */
public interface OldRecipeSerializer<T extends Recipe<?>> {
    OldRecipeSerializer<ShapedRecipe> SHAPED_RECIPE = T15Serializers.toOld(ShapedRecipe.SERIALIZER);
    OldRecipeSerializer<ShapelessRecipe> SHAPELESS_RECIPE = T15Serializers.toOld(ShapelessRecipe.SERIALIZER);
    OldRecipeSerializer<BookCloningRecipe> BOOK_CLONING = T15Serializers.toOld(BookCloningRecipe.SERIALIZER);
    OldRecipeSerializer<MapExtendingRecipe> MAP_EXTENDING = T15Serializers.toOld(MapExtendingRecipe.SERIALIZER);
    OldRecipeSerializer<FireworkRocketRecipe> FIREWORK_ROCKET = T15Serializers.toOld(FireworkRocketRecipe.SERIALIZER);
    OldRecipeSerializer<FireworkStarRecipe> FIREWORK_STAR = T15Serializers.toOld(FireworkStarRecipe.SERIALIZER);
    OldRecipeSerializer<FireworkStarFadeRecipe> FIREWORK_STAR_FADE = T15Serializers.toOld(FireworkStarFadeRecipe.SERIALIZER);
    OldRecipeSerializer<BannerDuplicateRecipe> BANNER_DUPLICATE = T15Serializers.toOld(BannerDuplicateRecipe.SERIALIZER);
    OldRecipeSerializer<ShieldDecorationRecipe> SHIELD_DECORATION = T15Serializers.toOld(ShieldDecorationRecipe.SERIALIZER);
    OldRecipeSerializer<RepairItemRecipe> REPAIR_ITEM = T15Serializers.toOld(RepairItemRecipe.SERIALIZER);
    OldRecipeSerializer<SmeltingRecipe> SMELTING_RECIPE = T15Serializers.toOld(SmeltingRecipe.SERIALIZER);
    OldRecipeSerializer<BlastingRecipe> BLASTING_RECIPE = T15Serializers.toOld(BlastingRecipe.SERIALIZER);
    OldRecipeSerializer<SmokingRecipe> SMOKING_RECIPE = T15Serializers.toOld(SmokingRecipe.SERIALIZER);
    OldRecipeSerializer<CampfireCookingRecipe> CAMPFIRE_COOKING_RECIPE = T15Serializers.toOld(CampfireCookingRecipe.SERIALIZER);
    OldRecipeSerializer<StonecutterRecipe> STONECUTTER = T15Serializers.toOld(StonecutterRecipe.SERIALIZER);
    OldRecipeSerializer<SmithingTransformRecipe> SMITHING_TRANSFORM = T15Serializers.toOld(SmithingTransformRecipe.SERIALIZER);
    OldRecipeSerializer<SmithingTrimRecipe> SMITHING_TRIM = T15Serializers.toOld(SmithingTrimRecipe.SERIALIZER);
    OldRecipeSerializer<DecoratedPotRecipe> DECORATED_POT_RECIPE = T15Serializers.toOld(DecoratedPotRecipe.SERIALIZER);

    T fromJson(Identifier id, JsonObject json);

    T fromNetwork(Identifier id, FriendlyByteBuf buf);

    void toNetwork(FriendlyByteBuf buf, T recipe);

    // Calls to the old methods for code that cannot name them (RecipeBridge, ported from 1.21.10).

    static Recipe<?> oldFromJson(OldRecipeSerializer<?> s, Identifier id, JsonObject json) { return s.fromJson(id, json); }

    static Recipe<?> oldFromNetwork(OldRecipeSerializer<?> s, Identifier id, FriendlyByteBuf buf) { return s.fromNetwork(id, buf); }

    @SuppressWarnings("unchecked")
    static void oldToNetwork(OldRecipeSerializer<?> s, FriendlyByteBuf buf, Recipe<?> recipe) { ((OldRecipeSerializer<Recipe<?>>) s).toNetwork(buf, recipe); }
}
