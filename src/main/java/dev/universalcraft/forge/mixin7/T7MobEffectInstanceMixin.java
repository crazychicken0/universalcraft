package dev.universalcraft.forge.mixin7;

import dev.universalcraft.forge.ForgeCurativeItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's curative items of an effect instance: taken from the effect when first asked for, and copied along with the
 * instance, as Forge did. Forge also saved a changed list with the effect; here it is not saved (see the report).
 */
@Mixin(MobEffectInstance.class)
abstract class T7MobEffectInstanceMixin implements ForgeCurativeItems.Instance {
    @Unique private List<ItemStack> universalcraft$curative;

    @Override
    public List<ItemStack> universalcraft$curativeItems() {
        if (universalcraft$curative == null) {
            universalcraft$curative = ((ForgeCurativeItems.Effect) ((MobEffectInstance) (Object) this).getEffect().value()).universalcraft$getCurativeItems();
        }
        return universalcraft$curative;
    }

    @Override
    public void universalcraft$setCurativeItems(List<ItemStack> items) {
        universalcraft$curative = items;
    }

    @Inject(method = "<init>(Lnet/minecraft/world/effect/MobEffectInstance;)V", at = @At("RETURN"))
    private void universalcraft$copyCurative(MobEffectInstance other, CallbackInfo ci) {
        List<ItemStack> theirs = ((T7MobEffectInstanceMixin) (Object) other).universalcraft$curative;
        universalcraft$curative = theirs == null ? null : new ArrayList<>(theirs);
    }
}