package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's getEquipmentSlotForItem asked the stack's getEquipmentSlot first. */
@Mixin(LivingEntity.class)
abstract class H26LivingMixin {
    @Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgeSlot(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
        EquipmentSlot slot = H26Hooks.equipmentSlot(stack);
        if (slot != null) cir.setReturnValue(slot);
    }
}
