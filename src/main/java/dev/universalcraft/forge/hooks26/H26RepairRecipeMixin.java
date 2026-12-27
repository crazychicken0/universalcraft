package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's crafting repair also asked isRepairable of the items. */
@Mixin(RepairItemRecipe.class)
abstract class H26RepairRecipeMixin {
    @Inject(method = "canCombine", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$forgeRepairable(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !(H26Hooks.repairable(a) && H26Hooks.repairable(b))) cir.setReturnValue(false);
    }
}
