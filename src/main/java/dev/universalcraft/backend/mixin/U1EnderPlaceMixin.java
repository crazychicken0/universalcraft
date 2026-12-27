package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.api.UBlockPlaceEvent;
import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UPlacedBlock;
import dev.universalcraft.api.UPos;
import dev.universalcraft.backend.Placement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * An enderman putting its block down, asked before it does. Both loaders report the position below the block
 * (their snapshot is taken there), and so does this.
 */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal")
abstract class U1EnderPlaceMixin {
    @Shadow @Final private EnderMan enderman;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/EnderMan$EndermanLeaveBlockGoal;canPlaceBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean universalcraft$enderPlace(@Coerce Object goal, Level level, BlockPos pos, BlockState carried, BlockState at, BlockState below, BlockPos belowPos, Operation<Boolean> original) {
        boolean can = original.call(goal, level, pos, carried, at, below, belowPos);
        if (!can || !UEvents.heard(UBlockPlaceEvent.class)) return can;
        BlockState current = level.getBlockState(belowPos);
        UPlacedBlock block = new UPlacedBlock((UPos) (Object) belowPos.immutable(), (UBlockState) (Object) current, (UBlockState) (Object) current, 3);
        return !Placement.post(level, List.of(block), level.getBlockState(belowPos.below()), enderman);
    }
}