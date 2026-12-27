package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CactusBlock.class)
abstract class U1CactusGrowMixin {
    /** Set from a growth that was allowed to its end; random ticks run one at a time on the server thread. */
    @Unique private boolean universalcraft$growing;
    @Inject(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;", ordinal = 0), cancellable = true)
    private void universalcraft$growing(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        universalcraft$growing = Growth.grows(level, pos, state, true);
        if (!universalcraft$growing) ci.cancel();
    }
    @Inject(method = "randomTick", at = @At("TAIL"))
    private void universalcraft$grown(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!universalcraft$growing) return;
        universalcraft$growing = false;
        Growth.grown(level, pos, state);
    }}
