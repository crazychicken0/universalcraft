package dev.universalcraft.forge;

import com.google.gson.JsonElement;
import dev.universalcraft.shim.OldIngredientValue;
import java.util.stream.Stream;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.common.crafting.VanillaIngredientSerializer;

/**
 * An ingredient of the game's own kind as Forge 1.20.1 had it, a list of entries, where today's game cannot hold it:
 * the empty ingredient, tags mixed with items, stacks with data, or entries of a mod's own kind. It is "vanilla" to
 * Forge's API (isVanilla, the "minecraft:item" serializer, the old JSON).
 */
public final class ForgeVanillaIngredient extends AbstractIngredient {
    public ForgeVanillaIngredient(Stream<? extends OldIngredientValue> values) {
        super(values);
    }

    @Override
    public boolean isSimple() {
        return true;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return VanillaIngredientSerializer.INSTANCE;
    }

    @Override
    public JsonElement toJson() {
        return ForgeIngredients.valuesToJson(universalcraft$values());
    }

    @Override
    public boolean isVanilla() {
        return true;
    }
}
