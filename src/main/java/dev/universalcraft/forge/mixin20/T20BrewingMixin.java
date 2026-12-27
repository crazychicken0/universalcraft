package dev.universalcraft.forge.mixin20;

import dev.universalcraft.shim.T20Brewing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mods' brewing recipes in the game's brewing (1.21.10). Vanilla's recipes win, as Forge's vanilla entry is first. */
@Mixin(PotionBrewing.class)
public class T20BrewingMixin {
    @Inject(method = "isIngredient", at = @At("RETURN"), cancellable = true)
    private void universalcraft$isIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && T20Brewing.isIngredient(stack)) cir.setReturnValue(true);
    }

    @Inject(method = "hasMix", at = @At("RETURN"), cancellable = true)
    private void universalcraft$hasMix(ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && !T20Brewing.output(input, ingredient).isEmpty()) cir.setReturnValue(true);
    }

    @Inject(method = "mix", at = @At("RETURN"), cancellable = true)
    private void universalcraft$mix(ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue() != input) return;
        ItemStack output = T20Brewing.output(input, ingredient);
        if (!output.isEmpty()) cir.setReturnValue(output);
    }
}
