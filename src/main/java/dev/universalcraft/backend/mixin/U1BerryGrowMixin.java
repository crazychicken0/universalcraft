package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SweetBerryBushBlock.class)
abstract class U1BerryGrowMixin {
    /** The roll the game made, while its remaining checks run; null when nobody listens. */
    @Unique private Boolean universalcraft$rolled;

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 0))
    private int universalcraft$roll(RandomSource random, int bound, Operation<Integer> original) {
        int roll = original.call(random, bound);
        universalcraft$rolled = Growth.heard() ? roll == 0 : null;
        return universalcraft$rolled == null ? roll : 0;
    }
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getRawBrightness(Lnet/minecraft/core/BlockPos;I)I"))
    private int universalcraft$light(ServerLevel level, BlockPos above, int darkening, Operation<Integer> original, @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockPos pos) {
        int light = original.call(level, above, darkening);
        if (universalcraft$rolled == null) return light;
        return light >= 9 && Growth.grows(level, pos, state, universalcraft$rolled) ? light : 0;
    }
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean universalcraft$grown(ServerLevel level, BlockPos at, BlockState next, int flags, Operation<Boolean> original, @Local(argsOnly = true) BlockState state) {
        boolean set = original.call(level, at, next, flags);
        Growth.grown(level, at, state);
        return set;
    }}
