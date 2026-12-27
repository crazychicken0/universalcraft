package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13CreativeTabs;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * tinkers13: Fabric API lays out the tabs at the end of buildAllTabContents, which tryRebuildTabContents calls; once
 * that returns, converted Forge mods' tabs take their places in Forge's order (T13CreativeTabs.layOut, idempotent).
 */
@Mixin(CreativeModeTabs.class)
abstract class T13TabsMixin {
    @Inject(method = "tryRebuildTabContents", at = @At("RETURN"))
    private static void universalcraft$forgeOrder(FeatureFlagSet flags, boolean op, HolderLookup.Provider registries, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) T13CreativeTabs.layOut();
    }
}
