package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.universalcraft.shim.RecipeBridge;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells old recipe serializers (fromJson took the id) which file is being read: the id is taken just before parsing. */
@Mixin(SimpleJsonResourceReloadListener.class)
abstract class OldRecipeIdMixin {
    @ModifyExpressionValue(method = "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/FileToIdConverter;fileToId(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;"))
    private static ResourceLocation universalcraft$recipeId(ResourceLocation id) {
        RecipeBridge.reading(id);
        return id;
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V",
            at = @At("RETURN"))
    private static void universalcraft$recipeIdDone(CallbackInfo ci) {
        RecipeBridge.reading(null);
    }
}
