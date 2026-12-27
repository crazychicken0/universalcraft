package dev.universalcraft.forge.mixin21;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A mod's override of 1.20.1's Entity.isInvulnerableTo, now universalcraft$isInvulnerableTo, is asked where the game
 * asks its own final check. Its default, which a super call reaches, is that check.
 */
@Mixin(Entity.class)
public abstract class T21EntityMixin {
    @Unique
    private boolean universalcraft$asking;

    @Shadow
    protected abstract boolean isInvulnerableToBase(DamageSource source);

    @Unique
    public boolean universalcraft$isInvulnerableTo(DamageSource source) {
        boolean outer = universalcraft$asking;
        universalcraft$asking = true;
        try {
            return isInvulnerableToBase(source);
        } finally {
            universalcraft$asking = outer;
        }
    }

    @Inject(method = "isInvulnerableToBase", at = @At("RETURN"), cancellable = true)
    private void universalcraft$ask(DamageSource source, CallbackInfoReturnable<Boolean> result) {
        if (universalcraft$asking || result.getReturnValueZ()) return;
        universalcraft$asking = true;
        try {
            if (universalcraft$isInvulnerableTo(source)) result.setReturnValue(true);
        } finally {
            universalcraft$asking = false;
        }
    }
}