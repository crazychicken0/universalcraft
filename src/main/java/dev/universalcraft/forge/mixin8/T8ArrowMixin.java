package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeArrows;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The knockback 1.20.1 kept on an arrow (set by bows for Punch, and by mods), added to the knockback the weapon's
 * enchantments give it now, the same push 1.20.1 made from it; and its "shot from a crossbow" flag.
 */
@Mixin(AbstractArrow.class)
abstract class T8ArrowMixin implements ForgeArrows.Arrow {
    @Unique private int universalcraft$knockback;
    @Unique private boolean universalcraft$crossbow;

    @ModifyVariable(method = "doKnockback", at = @At("STORE"), ordinal = 0)
    private double universalcraft$knockback(double knockback, LivingEntity target, DamageSource source) {
        return knockback + universalcraft$knockback;
    }

    @Override
    public int universalcraft$knockback() {
        return universalcraft$knockback;
    }

    @Override
    public void universalcraft$setKnockback(int knockback) {
        universalcraft$knockback = knockback;
    }

    @Override
    public boolean universalcraft$crossbow() {
        return universalcraft$crossbow;
    }

    @Override
    public void universalcraft$setCrossbow(boolean crossbow) {
        universalcraft$crossbow = crossbow;
    }
}
