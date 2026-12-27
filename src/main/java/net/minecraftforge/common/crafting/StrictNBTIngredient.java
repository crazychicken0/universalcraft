package net.minecraftforge.common.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.universalcraft.shim.OldIngredients;
import dev.universalcraft.shim.OldItemValue;
import dev.universalcraft.shim.WorldStacks;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Forge's "forge:nbt": one item with exactly the given data. Forge compared the damage and the stack's NBT; the
 * stack's data components hold both today, so they are compared instead.
 */
public class StrictNBTIngredient extends AbstractIngredient {
    private final ItemStack stack;

    protected StrictNBTIngredient(ItemStack stack) {
        super(Stream.of(new OldItemValue(stack)));
        this.stack = stack;
    }

    public static StrictNBTIngredient of(ItemStack stack) {
        return new StrictNBTIngredient(stack);
    }

    @Override
    public boolean test(ItemStack input) {
        if (input == null) return false;
        return ItemStack.isSameItemSameComponents(stack, input);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE).toString());
        json.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        json.addProperty("count", stack.getCount());
        net.minecraft.nbt.CompoundTag tag = WorldStacks.getTag(stack);
        if (tag != null) json.addProperty("nbt", tag.toString());
        return json;
    }

    public static class Serializer implements IIngredientSerializer<StrictNBTIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public StrictNBTIngredient parse(FriendlyByteBuf buffer) {
            return new StrictNBTIngredient(ItemStack.OPTIONAL_STREAM_CODEC.decode(OldIngredients.registryBuf(buffer)));
        }

        @Override
        public StrictNBTIngredient parse(JsonObject json) {
            return new StrictNBTIngredient(CraftingHelper.getItemStack(json, true));
        }

        @Override
        public void write(FriendlyByteBuf buffer, StrictNBTIngredient ingredient) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(OldIngredients.registryBuf(buffer), ingredient.stack);
        }
    }
}
