package dev.universalcraft.forge.mixin21;

import dev.universalcraft.forge.T21ItemHook;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A mod item's refusal to be hurt counts besides the stack's own damage resistance. */
@Mixin(ItemStack.class)
public abstract class T21ItemStackMixin {
    @Inject(method = "canBeHurtBy", at = @At("RETURN"), cancellable = true)
    private void universalcraft$itemRefuses(DamageSource source, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && !((T21ItemHook) ((ItemStack) (Object) this).getItem()).universalcraft$canBeHurtBy(source)) {
            result.setReturnValue(false);
        }
    }
}