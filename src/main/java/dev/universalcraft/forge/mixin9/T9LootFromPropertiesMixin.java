package dev.universalcraft.forge.mixin9;

import dev.universalcraft.forge.T9LootFrom;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Supplier;

/** Carries Forge's BlockBehaviour.Properties.lootFrom(supplier) (T9Loot.lootFrom) to the block made from it. */
@Mixin(BlockBehaviour.Properties.class)
abstract class T9LootFromPropertiesMixin implements T9LootFrom {
    @Unique private Supplier<? extends Block> universalcraft$lootFrom;

    @Override
    public Supplier<? extends Block> universalcraft$lootFrom() {
        return universalcraft$lootFrom;
    }

    @Override
    public void universalcraft$setLootFrom(Supplier<? extends Block> block) {
        universalcraft$lootFrom = block;
    }
}