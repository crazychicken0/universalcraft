package dev.universalcraft.forge.mixin40;

import dev.universalcraft.forge.T40ArmorStandHook;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * tinkers40: a mod's armour stand overrode brokenByPlayer to drop its own item. The game's method is private now, so the
 * game asks the hook first; a mod's override replaces it, and its super call runs the game's method.
 */
@Mixin(ArmorStand.class)
public abstract class T40ArmorStandMixin implements T40ArmorStandHook {
    @Shadow
    private void brokenByPlayer(ServerLevel level, DamageSource source) {
        throw new AssertionError();
    }

    @Shadow
    private void brokenByAnything(ServerLevel level, DamageSource source) {
        throw new AssertionError();
    }

    @Unique
    private boolean universalcraft$inHook;

    @Override
    public void universalcraft$brokenByPlayer(DamageSource source) {
        ServerLevel level = (ServerLevel) ((ArmorStand) (Object) this).level();
        boolean before = universalcraft$inHook;
        universalcraft$inHook = true;
        try {
            brokenByPlayer(level, source);
        } finally {
            universalcraft$inHook = before;
        }
    }

    @Override
    public void universalcraft$brokenByAnything(ServerLevel level, DamageSource source) {
        brokenByAnything(level, source);
    }

    @Inject(method = "brokenByPlayer", at = @At("HEAD"), cancellable = true)
    private void universalcraft$askMod(ServerLevel level, DamageSource source, CallbackInfo info) {
        if (universalcraft$inHook) return;
        universalcraft$inHook = true;
        try {
            universalcraft$brokenByPlayer(source);
        } finally {
            universalcraft$inHook = false;
        }
        info.cancel();
    }
}
