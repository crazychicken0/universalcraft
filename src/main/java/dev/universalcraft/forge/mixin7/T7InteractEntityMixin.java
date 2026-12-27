package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's PlayerInteractEvent.EntityInteract, on both sides, as a player who is not a spectator interacts with an entity. */
@Mixin(Player.class)
abstract class T7InteractEntityMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void universalcraft$entityInteract(CallbackInfoReturnable<InteractionResult> cir, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) InteractionHand hand) {
        Player self = (Player) (Object) this;
        if (self.isSpectator()) return;
        InteractionResult result = ForgeHooks.onInteractEntity(self, entity, hand);
        if (result != null) cir.setReturnValue(result);
    }
}