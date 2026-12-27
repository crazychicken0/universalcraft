package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GrowingPlantHeadBlock.class)
abstract class U1PlantHeadGrowMixin {
    @Shadow @Final private double growPerTickProbability;

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextDouble()D"))
    private double universalcraft$roll(RandomSource random, Operation<Double> original, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        double roll = original.call(random);
        if (!Growth.heard()) return roll;
        BlockPos target = pos.relative(((U1PlantAccessor) (Object) this).universalcraft$growthDirection());
        return Growth.grows(level, target, level.getBlockState(target), roll < growPerTickProbability) ? -1 : 2;
    }

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean universalcraft$grown(ServerLevel level, BlockPos at, BlockState next, Operation<Boolean> original) {
        boolean set = original.call(level, at, next);
        Growth.grown(level, at, level.getBlockState(at));
        return set;
    }}
