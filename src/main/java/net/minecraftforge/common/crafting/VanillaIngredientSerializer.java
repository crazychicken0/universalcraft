package net.minecraftforge.common.crafting;

import com.google.gson.JsonObject;
import dev.universalcraft.forge.ForgeIngredients;
import dev.universalcraft.shim.OldIngredients;
import dev.universalcraft.shim.OldItemValue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Forge's serializer for the game's own kind of ingredient ("minecraft:item"): entries in JSON, stacks on the network. */
public class VanillaIngredientSerializer implements IIngredientSerializer<Ingredient> {
    public static final VanillaIngredientSerializer INSTANCE = new VanillaIngredientSerializer();

    @Override
    public Ingredient parse(FriendlyByteBuf buffer) {
        int n = buffer.readVarInt();
        List<OldItemValue> values = new ArrayList<>(n);
        for (int i = 0; i < n; i++) values.add(new OldItemValue(ItemStack.OPTIONAL_STREAM_CODEC.decode(OldIngredients.registryBuf(buffer))));
        return ForgeIngredients.fromValues(values.stream());
    }

    @Override
    public Ingredient parse(JsonObject json) {
        return ForgeIngredients.fromValues(java.util.stream.Stream.of(ForgeIngredients.valueFromJson(json)));
    }

    @Override
    public void write(FriendlyByteBuf buffer, Ingredient ingredient) {
        ItemStack[] items = OldIngredients.getItems(ingredient);
        buffer.writeVarInt(items.length);
        RegistryFriendlyByteBuf out = OldIngredients.registryBuf(buffer);
        for (ItemStack stack : items) ItemStack.OPTIONAL_STREAM_CODEC.encode(out, stack);
    }
}
