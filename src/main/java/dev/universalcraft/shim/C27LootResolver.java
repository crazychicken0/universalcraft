package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** LootDataResolver as loot modifiers used it: the loot tables by id (they are reloadable registries now). */
@FunctionalInterface
public interface C27LootResolver {
    LootTable getLootTable(ResourceLocation id);

    static C27LootResolver of(LootContext context) {
        return id -> context.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
    }
}