package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Forge's item default hide flags (getDefaultTooltipHideFlags), added to the display the tooltip details are built with. */
@Mixin(ItemStack.class)
abstract class C32TooltipMixin {
    @ModifyVariable(method = "addDetailsToTooltip", at = @At("HEAD"), argsOnly = true)
    private TooltipDisplay universalcraft$defaultHideFlags(TooltipDisplay display) {
        return C32ClientHooks.tooltipDisplay((ItemStack) (Object) this, display);
    }
}
