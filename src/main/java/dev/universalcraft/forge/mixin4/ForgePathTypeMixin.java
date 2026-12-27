package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's getBlockPathType, asked first for a block that overrides it (with no mob, as Forge asked it here). */
@Mixin(WalkNodeEvaluator.class)
abstract class ForgePathTypeMixin {
    @Inject(method = "getPathTypeFromState", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$pathType(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> cir) {
        BlockState state = level.getBlockState(pos);
        if (!ForgeItemHooks.overrides(state.getBlock(), "getBlockPathType", BlockState.class, BlockGetter.class, BlockPos.class, Mob.class)) return;
        PathType type = ((ForgeItemHooks.StateAccess) state).getBlockPathType(level, pos, null);
        if (type != null) cir.setReturnValue(type);
    }
}