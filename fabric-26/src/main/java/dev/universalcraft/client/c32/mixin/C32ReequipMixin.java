package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The 26.4 copy of C32ReequipMixin: the first person item tick lives in FirstPersonHandsAndItems, given the player. */
@Mixin(FirstPersonHandsAndItems.class)
abstract class C32ReequipMixin {
    @Shadow private ItemStack mainHandItem;

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$reequip(ItemStack shown, ItemStack held, LocalPlayer player, CallbackInfoReturnable<Boolean> cir) {
        Boolean instant = C32ClientHooks.instantReplace(shown, held, shown == mainHandItem, player.getInventory().getSelectedSlot());
        if (instant != null) cir.setReturnValue(instant);
    }
}
