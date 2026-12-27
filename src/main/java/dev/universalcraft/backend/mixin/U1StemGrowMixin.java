package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StemBlock.class)
abstract class U1StemGrowMixin {
    /** Set from a growth that was allowed to its end; random ticks run one at a time on the server thread. */
    @Unique private boolean universalcraft$growing;
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 0))
    private int universalcraft$roll(RandomSource random, int bound, Operation<Integer> original, @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        int roll = original.call(random, bound);
        universalcraft$growing = Growth.grows(level, pos, state, roll == 0);
        return universalcraft$growing ? 0 : 1;
    }
    @Inject(method = "randomTick", at = @At("TAIL"))
    private void universalcraft$grown(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!universalcraft$growing) return;
        universalcraft$growing = false;
        Growth.grown(level, pos, state);
    }}
