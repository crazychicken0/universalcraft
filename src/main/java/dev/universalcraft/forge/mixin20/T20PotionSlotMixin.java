package dev.universalcraft.forge.mixin20;

import dev.universalcraft.shim.T20Brewing;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The menu's bottle slots take the mods' brewing inputs (1.21.10). */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$PotionSlot")
public class T20PotionSlotMixin {
    @Inject(method = "mayPlaceItem", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$mayPlaceItem(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && T20Brewing.isInput(stack)) cir.setReturnValue(true);
    }
}
