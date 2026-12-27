package dev.universalcraft.input.mixin;

import dev.universalcraft.shim.InputBridge;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Key mapping categories made for old mods, which named them with a translation key of their own, are shown with that
 * key, so the mod's lang file still names them.
 */
@Mixin(KeyMapping.Category.class)
abstract class CategoryLabelMixin {
    @Inject(method = "label", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldLabel(CallbackInfoReturnable<Component> cir) {
        String old = InputBridge.labelOf((KeyMapping.Category) (Object) this);
        if (old != null) cir.setReturnValue(Component.translatable(old));
    }
}
