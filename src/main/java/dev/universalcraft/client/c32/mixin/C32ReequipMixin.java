package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's re-equip hook in the first person renderer's tick: the shown stack is swapped for the held one without the
 * animation exactly when Forge's shouldCauseReequipAnimation says no (only for items that override it). The game asks
 * shouldInstantlyReplaceVisibleItem(shown, held) for the main hand first, then the off hand. (fabric-26 has its own
 * copy: the class is FirstPersonHandsAndItems there.)
 */
@Mixin(ItemInHandRenderer.class)
abstract class C32ReequipMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private ItemStack mainHandItem;

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$reequip(ItemStack shown, ItemStack held, CallbackInfoReturnable<Boolean> cir) {
        if (minecraft.player == null) return;
        Boolean instant = C32ClientHooks.instantReplace(shown, held, shown == mainHandItem, minecraft.player.getInventory().getSelectedSlot());
        if (instant != null) cir.setReturnValue(instant);
    }
}
