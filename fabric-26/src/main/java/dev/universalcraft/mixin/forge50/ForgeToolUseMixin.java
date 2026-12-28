package dev.universalcraft.mixin.forge50;

import dev.universalcraft.forge.ForgeToolUse;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's BlockToolModificationEvent, before an axe, hoe or shovel changes a block. */
@Mixin(ItemStack.class)
public class ForgeToolUseMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void uc$toolModification(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = ForgeToolUse.post((ItemStack) (Object) this, context);
        if (result != null) cir.setReturnValue(result);
    }
}