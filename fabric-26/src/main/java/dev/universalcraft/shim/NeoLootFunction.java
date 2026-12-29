package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

/** LootItemFunction as mods up to 1.21.1 implement it: it is not validated. */
public interface NeoLootFunction extends LootItemFunction {
    @Override
    default void validate(ValidationContext context) { }
}
