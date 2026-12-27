package dev.universalcraft.world.mixin;

import dev.universalcraft.shim.WorldItems;
import dev.universalcraft.shim.WorldStacks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    /** A tag handed out to an old mod may change later, so a copy of the stack needs its own. */
    @Inject(method = "copy", at = @At("RETURN"))
    private void universalcraft$copyTag(CallbackInfoReturnable<ItemStack> info) {
        WorldStacks.detach(info.getReturnValue());
    }

    @Inject(method = "inventoryTick", at = @At("HEAD"))
    private void universalcraft$tickOldItem(Level level, Entity holder, EquipmentSlot slot, CallbackInfo info) {
        WorldItems.tick((ItemStack) (Object) this, level, holder, slot);
    }
}
