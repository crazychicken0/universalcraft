package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's onLeftClickEntity, asked before a player attacks; true cancels the attack (ForgeHooks.onPlayerAttackTarget). */
@Mixin(Player.class)
abstract class ForgeLeftClickMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void universalcraft$onLeftClickEntity(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        // tinkers10: AttackEntityEvent comes first in ForgeHooks.onPlayerAttackTarget; cancelling stops the attack
        if (!dev.universalcraft.forge.T10Living.onAttackEntity(self, target)) {
            ci.cancel();
            return;
        }
        ItemStack stack = self.getMainHandItem();
        if (!stack.isEmpty() && ForgeItemHooks.item(stack.getItem()).onLeftClickEntity(stack, self, target)) ci.cancel();
    }
}