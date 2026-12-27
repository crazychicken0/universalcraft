package dev.universalcraft.forge.mixin21;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

/** tinkers21: a mod's constructor may replace its block's loot table, as 1.20.1 allowed. */
@Mixin(BlockBehaviour.class)
public interface T21BlockDropsAccess {
    @Mutable
    @Accessor("drops")
    void universalcraft$setDrops(Optional<ResourceKey<LootTable>> drops);
}