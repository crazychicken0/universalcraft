package dev.universalcraft.forge.mixin15;

import dev.universalcraft.shim.T15Serializers;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * tinkers15 (26.4): recipes are registry elements there, read one file at a time by loadFromResource. Old recipe
 * serializers were given the recipe's id with its JSON, so the id of the element being read is kept for them
 * (T15Serializers) while it is read, on the thread that reads it.
 */
@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
abstract class T15RecipeIdMixin {
    @Inject(method = "loadFromResource", at = @At("HEAD"))
    private static void universalcraft$readingId(com.mojang.serialization.Decoder<?> decoder, RegistryOps<?> ops, ResourceKey<?> key,
                                                 Resource resource, CallbackInfoReturnable<?> cir) {
        T15Serializers.reading(key.identifier());
    }

    @Inject(method = "loadFromResource", at = @At("RETURN"))
    private static void universalcraft$readingDone(com.mojang.serialization.Decoder<?> decoder, RegistryOps<?> ops, ResourceKey<?> key,
                                                  Resource resource, CallbackInfoReturnable<?> cir) {
        T15Serializers.reading(null);
    }
}
