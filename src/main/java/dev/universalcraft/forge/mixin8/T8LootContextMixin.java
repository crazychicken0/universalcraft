package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeLoot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Forge's LootContext.queriedLootTableId: the table whose roll global loot modifiers see (ForgeLoot). */
@Mixin(LootContext.class)
abstract class T8LootContextMixin implements ForgeLoot.Context {
    @Unique private ResourceLocation universalcraft$queriedId;

    @Override
    public ResourceLocation universalcraft$queriedId() {
        return universalcraft$queriedId;
    }

    @Override
    public void universalcraft$setQueriedId(ResourceLocation id) {
        universalcraft$queriedId = id;
    }
}
