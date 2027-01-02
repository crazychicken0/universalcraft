package dev.universalcraft.render.mixin;

import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A mod that asks to draw with no texture gets the missing one: the game would crash uploading it. */
@Mixin(TextureManager.class)
abstract class NoTextureMixin {
    @ModifyVariable(method = "getTexture", at = @At("HEAD"), argsOnly = true)
    private Identifier universalcraft$missingForNone(Identifier location) {
        return location == null ? MissingTextureAtlasSprite.getLocation() : location;
    }
}