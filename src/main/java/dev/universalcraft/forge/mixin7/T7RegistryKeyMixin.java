package dev.universalcraft.forge.mixin7;

import dev.universalcraft.shim.T7Registries;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The registry of registries names UniversalCraft's stand-ins for 1.20.1's potion and enchantment registries (see
 * T7Registries) as it named those registries: no registry holds them, so nothing else is answered differently.
 */
@Mixin(MappedRegistry.class)
abstract class T7RegistryKeyMixin {
    @Inject(method = "getKey", at = @At("HEAD"), cancellable = true)
    private void universalcraft$standInKey(Object value, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation key = T7Registries.keyOf(value);
        if (key != null) cir.setReturnValue(key);
    }
}
