package dev.universalcraft.forge.mixin9;

import dev.universalcraft.forge.T9LootFrom;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Supplier;

/** As Forge's lootTableSupplier: a block made with lootFrom(supplier) drops the loot table of the supplied block, looked up lazily. */
@Mixin(BlockBehaviour.class)
abstract class T9LootFromBlockMixin {
    @Shadow @Final protected BlockBehaviour.Properties properties;

    @Inject(method = "getLootTable", at = @At("HEAD"), cancellable = true)
    private void universalcraft$lootFrom(CallbackInfoReturnable<Optional<ResourceKey<LootTable>>> cir) {
        Supplier<? extends Block> from = ((T9LootFrom) properties).universalcraft$lootFrom();
        if (from == null) return;
        Block block = from.get();
        if (block != (Object) this) cir.setReturnValue(block.getLootTable());
    }
}