package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * NeoForge's {@code new Ingredient(ICustomIngredient)}, as a Fabric custom ingredient. On this side it matches as the
 * mod's ingredient says. What is sent or written is only the items it matches, so a client is told no more than those.
 */
public final class NeoIngredients {
    private static final StreamCodec<RegistryFriendlyByteBuf, Adapter> STREAM = ByteBufCodecs.holderRegistry(net.minecraft.core.registries.Registries.ITEM)
            .apply(ByteBufCodecs.list()).map(NeoIngredients::listed, a -> a.items().toList());
    private static final MapCodec<Adapter> CODEC = BuiltInRegistries.ITEM.holderByNameCodec().listOf().fieldOf("items")
            .xmap(NeoIngredients::listed, a -> a.items().toList());
    private static final CustomIngredientSerializer<Adapter> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public Identifier getIdentifier() {
            return Identifier.fromNamespaceAndPath("universalcraft", "neoforge_ingredient");
        }

        @Override
        public MapCodec<Adapter> getCodec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Adapter> getStreamCodec() {
            return STREAM;
        }
    };

    static {
        CustomIngredientSerializer.register(SERIALIZER);
    }

    public static Ingredient of(Object custom) {
        return new Adapter(custom, null).toVanilla();
    }

    private static Adapter listed(List<Holder<Item>> items) {
        return new Adapter(null, items);
    }

    /** Either the mod's ingredient or, when read back, the items it matched. */
    private record Adapter(Object custom, List<Holder<Item>> listed) implements CustomIngredient {
        @Override
        public boolean test(ItemStack stack) {
            if (custom == null) return listed.stream().anyMatch(stack::is);
            return (Boolean) ask("test", new Class<?>[] {ItemStack.class}, stack);
        }

        @Override
        public Stream<Holder<Item>> items() {
            if (custom == null) return listed.stream();
            return ((Stream<?>) ask("getItems", new Class<?>[0])).map(s -> (Holder<Item>) ((ItemStack) s).getItem().builtInRegistryHolder())
                    .distinct();
        }

        @Override
        public boolean requiresTesting() {
            return custom != null && !(Boolean) ask("isSimple", new Class<?>[0]);
        }

        @Override
        public CustomIngredientSerializer<?> getSerializer() {
            return SERIALIZER;
        }

        private Object ask(String name, Class<?>[] types, Object... arguments) {
            try {
                Class<?> api = Class.forName("net.neoforged.neoforge.common.crafting.ICustomIngredient", false, custom.getClass().getClassLoader());
                return api.getMethod(name, types).invoke(custom, arguments);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("custom ingredient " + custom.getClass().getName(), e);
            }
        }
    }
}
