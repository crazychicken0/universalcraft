package dev.universalcraft.forge;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;

/**
 * The Fabric API side of a Forge ingredient: what Fabric's custom ingredient asks, answered by the AbstractIngredient
 * that owns it, and a Fabric serializer for each Forge one so that Fabric's codecs read and write Forge ingredients
 * in their own JSON and network forms. Fabric API's recipe API changed its method names in 26.x; fabric-26 has its own copy.
 */
public final class ForgeIngredientBridge implements CustomIngredient {
    private AbstractIngredient owner;

    private ForgeIngredientBridge() { }

    public static CustomIngredient create() {
        return new ForgeIngredientBridge();
    }

    public static void attach(CustomIngredient bridge, AbstractIngredient owner) {
        ((ForgeIngredientBridge) bridge).owner = owner;
    }

    @Override
    public boolean test(ItemStack stack) {
        return owner.test(stack);
    }

    @Override
    public Stream<Holder<Item>> getMatchingItems() {
        return owner.items();
    }

    @Override
    public boolean requiresTesting() {
        return !owner.isSimple();
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return Adapter.of(owner.getSerializer());
    }

    /** Fabric's codecs read a custom ingredient and wrap it; the Forge ingredient already is one. */
    @Override
    public Ingredient toVanilla() {
        return owner;
    }

    /** Makes Fabric's codecs know a Forge serializer under its Forge id. */
    static void register(ResourceLocation id, IIngredientSerializer<?> serializer) {
        CustomIngredientSerializer.register(new Adapter(id, serializer));
    }

    private record Adapter(ResourceLocation id, IIngredientSerializer<?> forge) implements CustomIngredientSerializer<ForgeIngredientBridge> {
        static Adapter of(IIngredientSerializer<?> forge) {
            ResourceLocation id = ForgeIngredients.id(forge);
            if (id == null) throw new IllegalStateException("Forge ingredient serializer not registered with CraftingHelper: " + forge);
            return (Adapter) CustomIngredientSerializer.get(id);
        }

        @Override
        public ResourceLocation getIdentifier() {
            return id;
        }

        @Override
        public MapCodec<ForgeIngredientBridge> getCodec() {
            return ForgeIngredients.jsonCodec(id, forge).xmap(i -> (ForgeIngredientBridge) i.getCustomIngredient(), b -> b.owner);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ForgeIngredientBridge> getPacketCodec() {
            return StreamCodec.of((buf, b) -> ForgeIngredients.write(forge, buf, b.owner),
                    buf -> (ForgeIngredientBridge) ForgeIngredients.forge(forge.parse(buf)).getCustomIngredient());
        }
    }
}
