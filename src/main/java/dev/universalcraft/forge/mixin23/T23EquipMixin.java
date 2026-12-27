package dev.universalcraft.forge.mixin23;

import dev.universalcraft.shim.T23Equipable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** tinkers23: Equipable items and blocks of mods go on in their slot (T23Equipable). */
@Mixin(LivingEntity.class)
public abstract class T23EquipMixin {
    @Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$slot(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
        EquipmentSlot slot = T23Equipable.slot(stack);
        if (slot != null) cir.setReturnValue(slot);
    }

    @Inject(method = "isEquippableInSlot", at = @At("HEAD"), cancellable = true)
    private void universalcraft$fits(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        EquipmentSlot own = T23Equipable.slot(stack);
        if (own != null) cir.setReturnValue(own == slot);
    }
}