package dev.universalcraft.gui2.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.gui.ForgeInput;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's InputEvent.InteractionKeyMappingTriggered for the use key: posted for each hand as startUseItem comes to it,
 * where Forge posted it; cancelling ends startUseItem there (after swinging that hand, unless told not to), as in Forge.
 */
@Mixin(Minecraft.class)
abstract class ForgeUseItemMixin {
    @Inject(method = "startUseItem", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private void universalcraft$useKey(CallbackInfo info, @Local InteractionHand hand) {
        if (ForgeInput.useCancelled((Minecraft) (Object) this, hand)) info.cancel();
    }
}
