package dev.universalcraft.world.mixinb26;

import dev.universalcraft.shim.B26Enchant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * biomes26: where the game runs a hit's post-attack enchantment effects (Slime.dealDamage, projectiles and the like),
 * which is where the old game called Entity.doEnchantDamageEffects on the entity that hit, a converted mod's override
 * of that method runs instead (B26Enchant); its super call runs these effects.
 */
@Mixin(EnchantmentHelper.class)
abstract class B26EnchantmentHelperMixin {
    @Inject(method = "doPostAttackEffects", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$oldEnchantDamageEffects(ServerLevel level, Entity target, DamageSource source, CallbackInfo ci) {
        if (B26Enchant.fromGame(target, source)) ci.cancel();
    }
}
