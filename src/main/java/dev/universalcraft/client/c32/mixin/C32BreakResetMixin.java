package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's MultiPlayerGameMode.sameDestroyTarget: with a tool in hand both before and now, breaking goes on unless the
 * breaking tool's shouldCauseBlockBreakReset says otherwise (only for items that override it).
 */
@Mixin(MultiPlayerGameMode.class)
abstract class C32BreakResetMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private BlockPos destroyBlockPos;
    @Shadow private ItemStack destroyingItem;

    @Inject(method = "sameDestroyTarget", at = @At("HEAD"), cancellable = true)
    private void universalcraft$breakReset(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (minecraft.player == null) return;
        Boolean same = C32ClientHooks.sameTool(destroyingItem, minecraft.player.getMainHandItem());
        if (same != null) cir.setReturnValue(pos.equals(destroyBlockPos) && same);
    }
}
