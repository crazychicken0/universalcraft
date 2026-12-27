package dev.universalcraft.forge.mixin10;

import dev.universalcraft.forge.T10Living;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's Player patch for the combat events: LivingAttackEvent at the start of hurt (ForgeHooks.onPlayerAttack),
 * LivingHurtEvent and LivingDamageEvent in the player's own actuallyHurt, LivingDeathEvent at the start of die.
 */
@Mixin(Player.class)
abstract class T10PlayerMixin {
    @Unique private float universalcraft$hurt = Float.NaN;

    @Unique
    private Player universalcraft$self() {
        return (Player) (Object) this;
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void universalcraft$attack(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!T10Living.onLivingAttack(universalcraft$self(), source, amount)) cir.setReturnValue(false);
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void universalcraft$hurt(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
        universalcraft$hurt = Float.NaN;
        if (universalcraft$self().isInvulnerableTo(level, source)) return;
        float hurt = T10Living.onLivingHurt(universalcraft$self(), source, amount);
        if (hurt <= 0) {
            ci.cancel();
            return;
        }
        universalcraft$hurt = hurt;
    }

    @ModifyArg(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"), index = 1)
    private float universalcraft$hurtAmount(float amount) {
        float hurt = universalcraft$hurt;
        universalcraft$hurt = Float.NaN;
        return Float.isNaN(hurt) ? amount : hurt;
    }

    /** As in Forge's Player: right after absorption, before the absorbed-damage stat (5th load of the amount's slot). */
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "LOAD", ordinal = 4), index = 3, argsOnly = true)
    private float universalcraft$damage(float damage, ServerLevel level, DamageSource source, float amount) {
        return T10Living.onLivingDamage(universalcraft$self(), source, damage);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void universalcraft$death(DamageSource source, CallbackInfo ci) {
        if (T10Living.onLivingDeath(universalcraft$self(), source)) ci.cancel();
    }
}