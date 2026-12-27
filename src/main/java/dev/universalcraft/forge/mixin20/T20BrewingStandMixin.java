package dev.universalcraft.forge.mixin20;

import dev.universalcraft.shim.T20Brewing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hoppers may put the mods' bottles and ingredients into a brewing stand. */
@Mixin(BrewingStandBlockEntity.class)
public class T20BrewingStandMixin {
    @Inject(method = "canPlaceItem", at = @At("RETURN"), cancellable = true)
    private void universalcraft$canPlaceItem(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        if (slot == 3 && T20Brewing.isIngredient(stack)) cir.setReturnValue(true);
        else if (slot < 3 && ((BrewingStandBlockEntity) (Object) this).getItem(slot).isEmpty() && T20Brewing.isInput(stack)) cir.setReturnValue(true);
    }
}
