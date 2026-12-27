package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's anvil gave no result for an enchanted book that the item's isBookEnchantable refuses. */
@Mixin(AnvilMenu.class)
abstract class H26AnvilMixin {
    @Shadow @Final private DataSlot cost;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void universalcraft$forgeBook(CallbackInfo ci) {
        AnvilMenu self = (AnvilMenu) (Object) this;
        if (H26Hooks.bookEnchantable(self.getSlot(0).getItem(), self.getSlot(1).getItem())) return;
        self.getSlot(self.getResultSlot()).set(ItemStack.EMPTY);
        cost.set(0);
        self.broadcastChanges();
    }
}
