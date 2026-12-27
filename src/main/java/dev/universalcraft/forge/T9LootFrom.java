package dev.universalcraft.forge;

import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

/** BlockBehaviour.Properties with Forge's lootFrom supplier (tinkers9; mixin9.T9LootFromPropertiesMixin). */
public interface T9LootFrom {
    Supplier<? extends Block> universalcraft$lootFrom();

    void universalcraft$setLootFrom(Supplier<? extends Block> block);
}