package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's onBlockStartBreak: after the game-master block check, the held stack may take over breaking the block. */
@Mixin(ServerPlayerGameMode.class)
abstract class ForgeBlockStartBreakMixin {
    @Shadow @Final protected ServerPlayer player;

    @Inject(method = "destroyBlock", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;blockActionRestricted(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/GameType;)Z"))
    private void universalcraft$onBlockStartBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (((ForgeItemHooks.StackAccess) (Object) player.getMainHandItem()).onBlockStartBreak(pos, player)) cir.setReturnValue(false);
    }
}