package dev.universalcraft.recipes26.mixin;

import dev.universalcraft.recipes26.R26Recipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * recipes26: marks the reading of one recipe file by the registry loader (item components are not bound then), so that
 * old serializers leave the recipe for later (R26Recipes). The method catches everything, so RETURN always runs.
 */
@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
abstract class R26RecipeLoadMixin {
    @Inject(method = "loadFromResource", at = @At("HEAD"))
    private static void universalcraft$recipeFile(com.mojang.serialization.Decoder<?> decoder, RegistryOps<?> ops, ResourceKey<?> key,
                                                  Resource resource, CallbackInfoReturnable<?> cir) {
        if (key.isFor(Registries.RECIPE)) R26Recipes.loading(true);
    }

    @Inject(method = "loadFromResource", at = @At("RETURN"))
    private static void universalcraft$recipeFileDone(com.mojang.serialization.Decoder<?> decoder, RegistryOps<?> ops, ResourceKey<?> key,
                                                      Resource resource, CallbackInfoReturnable<?> cir) {
        R26Recipes.loading(false);
    }
}
