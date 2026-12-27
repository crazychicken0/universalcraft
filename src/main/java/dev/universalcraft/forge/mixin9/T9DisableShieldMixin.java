package dev.universalcraft.forge.mixin9;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.T9Shield;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player's raised shield is disabled as the attacker's item's Forge canDisableShield says (T9Shield). */
@Mixin(Player.class)
abstract class T9DisableShieldMixin {
    @WrapOperation(method = "blockUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getSecondsToDisableBlocking()F"))
    private float universalcraft$canDisableShield(LivingEntity attacker, Operation<Float> original) {
        return T9Shield.seconds((Player) (Object) this, attacker, original.call(attacker));
    }
}