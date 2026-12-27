package dev.universalcraft.world.mixin;

import dev.universalcraft.shim.WorldBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the position a neighbour update came from, which blocks are no longer told. */
@Mixin(targets = "net.minecraft.world.level.redstone.CollectingNeighborUpdater$MultiNeighborUpdate")
abstract class MultiNeighborUpdateMixin {
    @Shadow @Final private BlockPos sourcePos;

    @Inject(method = "runNext", at = @At("HEAD"))
    private void universalcraft$begin(Level level, CallbackInfoReturnable<Boolean> info) { WorldBlocks.updating(sourcePos); }

    @Inject(method = "runNext", at = @At("RETURN"))
    private void universalcraft$end(Level level, CallbackInfoReturnable<Boolean> info) { WorldBlocks.updating(null); }
}
