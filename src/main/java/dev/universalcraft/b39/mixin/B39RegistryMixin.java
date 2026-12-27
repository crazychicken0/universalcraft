package dev.universalcraft.b39.mixin;

import dev.universalcraft.b39.Nameable;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every way of registering ends here, so this is where an item or block made without an id gets its name. */
@Mixin(MappedRegistry.class)
abstract class B39RegistryMixin {
    @Inject(method = "register", at = @At("HEAD"))
    private void universalcraft$name(ResourceKey<Object> key, Object value, RegistrationInfo info, CallbackInfoReturnable<Holder.Reference<Object>> cir) {
        if (value instanceof Nameable made) made.universalcraft$name(key);
    }
}
