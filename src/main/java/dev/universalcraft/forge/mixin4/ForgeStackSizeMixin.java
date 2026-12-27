package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's ItemStack.getMaxStackSize, which asks the item. fabric-26 has its own copy, as 26.4 moved the method. */
@Mixin(ItemStack.class)
abstract class ForgeStackSizeMixin {
    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void universalcraft$maxStackSize(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Item item = self.getItem();
        if (ForgeItemHooks.overrides(item, "getMaxStackSize", ItemStack.class)) {
            cir.setReturnValue(ForgeItemHooks.item(item).getMaxStackSize(self));
            return;
        }
        // A size a mod set on the item holds for every stack that has no size of its own.
        Integer given = dev.universalcraft.shim.OldItemFields.stackSize(item);
        if (given != null && ForgeItemHooks.vanillaMaxStackSize(self) == item.getDefaultMaxStackSize()) cir.setReturnValue(given);
    }
}