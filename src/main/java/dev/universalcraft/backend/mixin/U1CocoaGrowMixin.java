package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;

@Mixin(CocoaBlock.class)
abstract class U1CocoaGrowMixin {
    /** The roll the game made, while its remaining checks run; null when nobody listens. */
    @Unique private Boolean universalcraft$rolled;

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 0))
    private int universalcraft$roll(RandomSource random, int bound, Operation<Integer> original) {
        int roll = original.call(random, bound);
        universalcraft$rolled = Growth.heard() ? roll == 0 : null;
        return universalcraft$rolled == null ? roll : 0;
    }
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean universalcraft$grow(ServerLevel level, BlockPos at, BlockState next, int flags, Operation<Boolean> original, @Local(argsOnly = true) BlockState state) {
        if (universalcraft$rolled != null && !Growth.grows(level, at, state, universalcraft$rolled)) return false;
        boolean set = original.call(level, at, next, flags);
        Growth.grown(level, at, state);
        return set;
    }}
