package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.backend.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.world.level.Level;

@Mixin(BambooStalkBlock.class)
abstract class U1BambooGrowMixin {
    /** The roll the game made, while its remaining checks run; null when nobody listens. */
    @Unique private Boolean universalcraft$rolled;

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 0))
    private int universalcraft$roll(RandomSource random, int bound, Operation<Integer> original) {
        int roll = original.call(random, bound);
        universalcraft$rolled = Growth.heard() ? roll == 0 : null;
        return universalcraft$rolled == null ? roll : 0;
    }
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BambooStalkBlock;growBamboo(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;I)V"))
    private void universalcraft$grow(BambooStalkBlock bamboo, BlockState state, Level level, BlockPos pos, RandomSource random, int height, Operation<Void> original) {
        if (universalcraft$rolled != null && !Growth.grows(level, pos, state, universalcraft$rolled)) return;
        original.call(bamboo, state, level, pos, random, height);
        Growth.grown(level, pos, state);
    }}
