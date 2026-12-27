package dev.universalcraft.screens33.hooks;

import dev.universalcraft.shim.S33ItemAnswers;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** screens33: a mod item's own repair and enchanting answers. */
@Mixin(ItemStack.class)
abstract class S33ItemStackMixin {
    @Shadow
    public abstract net.minecraft.world.item.Item getItem();

    @Inject(method = "isValidRepairItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$modRepair(ItemStack repair, CallbackInfoReturnable<Boolean> info) {
        if (S33ItemAnswers.overrides(getItem(), "universalcraft$isValidRepairItem", ItemStack.class, ItemStack.class)) {
            info.setReturnValue(((S33ItemAnswers) getItem()).universalcraft$isValidRepairItem((ItemStack) (Object) this, repair));
        }
    }

    /** 1.20.1: an unstackable item with durability and a value above 0 could be enchanted at the table. */
    @Inject(method = "isEnchantable", at = @At("RETURN"), cancellable = true)
    private void universalcraft$modEnchantable(CallbackInfoReturnable<Boolean> info) {
        ItemStack self = (ItemStack) (Object) this;
        if (!info.getReturnValueZ() && S33ItemAnswers.overrides(getItem(), "universalcraft$enchantmentValue")
                && self.getMaxStackSize() == 1 && self.getMaxDamage() > 0 && !self.isEnchanted()
                && ((S33ItemAnswers) getItem()).universalcraft$enchantmentValue() > 0) {
            info.setReturnValue(true);
        }
    }
}