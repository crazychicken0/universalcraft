package dev.universalcraft.forge.mixin40;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * tinkers40: the game's armour trim textures moved after 1.20.1. An old mod that draws trims itself asks for them by
 * the old path (textures/trims/models/armor/coast[_leggings].png); if nothing has that file, the new one answers.
 */
@Mixin(MultiPackResourceManager.class)
public abstract class T40ResourcesMixin {
    @Inject(method = "getResource", at = @At("RETURN"), cancellable = true)
    private void universalcraft$oldTrimPath(ResourceLocation id, CallbackInfoReturnable<Optional<Resource>> info) {
        String old = "textures/trims/models/armor/";
        if (info.getReturnValue().isPresent() || !id.getNamespace().equals("minecraft") || !id.getPath().startsWith(old)
                || !id.getPath().endsWith(".png")) {
            return;
        }
        String name = id.getPath().substring(old.length(), id.getPath().length() - 4);
        String layer = "humanoid";
        if (name.endsWith("_leggings")) {
            layer = "humanoid_leggings";
            name = name.substring(0, name.length() - "_leggings".length());
        }
        info.setReturnValue(((MultiPackResourceManager) (Object) this).getResource(
                ResourceLocation.withDefaultNamespace("textures/trims/entity/" + layer + "/" + name + ".png")));
    }
}
