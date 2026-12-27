package dev.universalcraft.screens33.hooks;

import dev.universalcraft.shim.C27Props;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** screens33: wolves eat a mod's meat, as they did by FoodProperties.isMeat in 1.20.1. */
@Mixin(Wolf.class)
abstract class S33WolfMixin {
    @Inject(method = "isFood", at = @At("RETURN"), cancellable = true)
    private void universalcraft$modMeat(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() && C27Props.isMeat(stack.get(DataComponents.FOOD))) info.setReturnValue(true);
    }
}