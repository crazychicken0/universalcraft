package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;

/**
 * Stands in for ApplyBonusCount.FormulaDeserializer (gone since formulas have codecs): reads a formula from its
 * "parameters" object. T8Loot.formulas makes one for each of the game's formula types.
 */
@FunctionalInterface
public interface T8FormulaDeserializer {
    ApplyBonusCount.Formula deserialize(JsonObject json, JsonDeserializationContext context);
}
