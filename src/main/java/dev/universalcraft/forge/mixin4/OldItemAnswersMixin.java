package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldItemParts;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * For the stand-ins of TieredItem and ArmorItem (and the mod items extending them), the stack asks the item, as
 * 1.20.1 did: ItemStack.isEnchantable was item.isEnchantable(stack) and not yet enchanted; the anvil's repair check
 * was item.isValidRepairItem(stack, repair). The game asks data components here instead.
 */
@Mixin(ItemStack.class)
abstract class OldItemAnswersMixin {
    @Shadow
    public abstract net.minecraft.world.item.Item getItem();

    @Shadow
    public abstract boolean isEnchanted();

    @Inject(method = "isEnchantable", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldEnchantable(CallbackInfoReturnable<Boolean> info) {
        if (getItem() instanceof OldItemParts.Answers old) {
            info.setReturnValue(old.universalcraft$isEnchantable((ItemStack) (Object) this) && !isEnchanted());
        }
    }

    @Inject(method = "isValidRepairItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldRepair(ItemStack repair, CallbackInfoReturnable<Boolean> info) {
        if (getItem() instanceof OldItemParts.Answers old) {
            info.setReturnValue(old.universalcraft$isValidRepairItem((ItemStack) (Object) this, repair));
        }
    }
}
