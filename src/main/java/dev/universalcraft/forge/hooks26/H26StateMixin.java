package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's BlockState.getPistonPushReaction: the block's answer first, if its class overrides the hook. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class H26StateMixin {
    @Inject(method = "getPistonPushReaction", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgePushReaction(CallbackInfoReturnable<PushReaction> cir) {
        BlockState self = (BlockState) (Object) this;
        if (!H26Hooks.overrides(self.getBlock(), "getPistonPushReaction", BlockState.class)) return;
        PushReaction reaction = H26Hooks.block(self).getPistonPushReaction(self);
        if (reaction != null) cir.setReturnValue(reaction);
    }
}
