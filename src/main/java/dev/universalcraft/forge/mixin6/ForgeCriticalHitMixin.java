package dev.universalcraft.forge.mixin6;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Forge's CriticalHitEvent, at Forge's place in Player.attack: as the game decides whether the hit is critical, the
 * event decides instead, and a critical hit multiplies the damage by the event's modifier rather than 1.5. Local 9 is
 * that decision in both 1.21.10 and 26.4 (stored once; it also drives the critical hit's sound and particles, as in
 * Forge), and the first 1.5 in the method is its multiplier.
 */
@Mixin(Player.class)
abstract class ForgeCriticalHitMixin {
    @Unique private float universalcraft$critModifier = 1.5F;

    @ModifyVariable(method = "attack", at = @At("STORE"), index = 9)
    private boolean universalcraft$criticalHit(boolean vanillaCritical, Entity target) {
        CriticalHitEvent event = ForgeHooks.getCriticalHit((Player) (Object) this, target, vanillaCritical, vanillaCritical ? 1.5F : 1.0F);
        universalcraft$critModifier = event == null ? 1.5F : event.getDamageModifier();
        return event != null;
    }

    @ModifyConstant(method = "attack", constant = @Constant(floatValue = 1.5F, ordinal = 0))
    private float universalcraft$criticalModifier(float vanilla) {
        return universalcraft$critModifier;
    }
}
