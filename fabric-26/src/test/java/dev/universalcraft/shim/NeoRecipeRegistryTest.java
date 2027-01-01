package dev.universalcraft.shim;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;

class NeoRecipeRegistryTest {
    @Test
    @SuppressWarnings("unchecked")
    void trimConstructorsUseTheDecodingDataPackAndThenTheConnection() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var serializer = new LegacySerializer();
        RecipeSerializer<SmithingTrimRecipe> game = NeoRecipes.toGame(serializer);
        var pack = registries();
        var connection = registries();

        // A custom smithing recipe can extend the old trim recipe with an unrelated template.
        var ops = pack.createSerializationContext(JsonOps.INSTANCE);
        game.codec().codec().parse(ops, JsonParser.parseString("{\"trim\":false}")).getOrThrow();
        assertSame(pack.getOrThrow(TrimPatterns.SENTRY), serializer.pattern);

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), connection);
        try {
            buf.writeBoolean(true);
            game.streamCodec().decode(buf);
            assertSame(connection.getOrThrow(TrimPatterns.WARD), serializer.pattern);
        } finally {
            buf.release();
        }
        game.codec().codec().parse(ops, JsonParser.parseString("{\"trim\":true}")).getOrThrow();
        assertSame(pack.getOrThrow(TrimPatterns.WARD), serializer.pattern);
    }

    private static RegistryAccess registries() {
        var patterns = new MappedRegistry<>(Registries.TRIM_PATTERN, Lifecycle.stable());
        for (var key : List.of(TrimPatterns.SENTRY, TrimPatterns.WARD)) {
            patterns.register(key, new TrimPattern(key.identifier(), Component.literal("test"), false), RegistrationInfo.BUILT_IN);
        }
        return new RegistryAccess.ImmutableRegistryAccess(List.of(patterns.freeze()));
    }

    private static final class LegacySerializer implements NeoRecipeSerializer<SmithingTrimRecipe> {
        private Holder<TrimPattern> pattern;

        private SmithingTrimRecipe read(boolean trim) {
            var template = Ingredient.of(trim ? Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE : Items.PAPER);
            pattern = NeoCalls.trimPattern(template);
            return new SmithingTrimRecipe(NeoCalls.commonInfoShown(), template, Ingredient.of(Items.IRON_HELMET),
                    Ingredient.of(Items.DIAMOND), pattern);
        }

        private boolean isTrim(SmithingTrimRecipe recipe) {
            return recipe.templateIngredient().orElseThrow().equals(Ingredient.of(Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE));
        }

        @Override public MapCodec<SmithingTrimRecipe> codec() {
            return Codec.BOOL.fieldOf("trim").xmap(this::read, this::isTrim);
        }

        @Override public StreamCodec<RegistryFriendlyByteBuf, SmithingTrimRecipe> streamCodec() {
            return StreamCodec.of((buf, recipe) -> buf.writeBoolean(isTrim(recipe)), buf -> read(buf.readBoolean()));
        }
    }
}
