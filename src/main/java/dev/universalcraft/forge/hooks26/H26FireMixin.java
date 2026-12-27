package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * screens33: a block that overrides Forge's getFlammability or getFireSpreadSpeed is asked. The game's fire looks odds
 * up by state alone, so the hook gets an empty level, the zero position and the top face: an override that reads the
 * world around it answers for that.
 */
@Mixin(FireBlock.class)
abstract class H26FireMixin {
    @Inject(method = "getBurnOdds(Lnet/minecraft/world/level/block/state/BlockState;)I", at = @At("HEAD"), cancellable = true)
    private void universalcraft$flammability(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (H26Hooks.overrides(state.getBlock(), "getFlammability", BlockState.class, BlockGetter.class, BlockPos.class, Direction.class)) {
            cir.setReturnValue(((H26Hooks.BlockHooks) state.getBlock()).getFlammability(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP));
        }
    }

    @Inject(method = "getIgniteOdds(Lnet/minecraft/world/level/block/state/BlockState;)I", at = @At("HEAD"), cancellable = true)
    private void universalcraft$spreadSpeed(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (H26Hooks.overrides(state.getBlock(), "getFireSpreadSpeed", BlockState.class, BlockGetter.class, BlockPos.class, Direction.class)) {
            cir.setReturnValue(((H26Hooks.BlockHooks) state.getBlock()).getFireSpreadSpeed(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP));
        }
    }
}