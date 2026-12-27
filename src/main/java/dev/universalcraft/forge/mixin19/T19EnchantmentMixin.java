package dev.universalcraft.forge.mixin19;

import dev.universalcraft.shim.T19Misc;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** tinkers19: an old mod's "Enchantment.slots = ..." (T19Misc.setEnchantmentSlots) decides where the enchantment works. */
@Mixin(Enchantment.class)
abstract class T19EnchantmentMixin {
    @Inject(method = "matchingSlot", at = @At("HEAD"), cancellable = true)
    private void universalcraft$slotOverride(EquipmentSlot slot, CallbackInfoReturnable<Boolean> info) {
        Boolean allowed = T19Misc.overrideAllows((Enchantment) (Object) this, slot);
        if (allowed != null) {
            info.setReturnValue(allowed);
        }
    }
}
