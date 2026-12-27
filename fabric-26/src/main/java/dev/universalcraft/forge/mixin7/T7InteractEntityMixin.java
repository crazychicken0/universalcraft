package dev.universalcraft.forge.mixin7;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 26.4 copy (interactOn takes the spot too). Forge's PlayerInteractEvent.EntityInteract, on both sides, as a player who is not a spectator interacts with an entity. */
@Mixin(Player.class)
abstract class T7InteractEntityMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void universalcraft$entityInteract(Entity entity, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        if (self.isSpectator()) return;
        InteractionResult result = ForgeHooks.onInteractEntity(self, entity, hand);
        if (result != null) cir.setReturnValue(result);
    }
}