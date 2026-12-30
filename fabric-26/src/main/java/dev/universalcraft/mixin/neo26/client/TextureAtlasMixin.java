package dev.universalcraft.mixin.neo26.client;

import dev.universalcraft.neo.NeoClientEvents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts NeoForge's TextureAtlasStitchedEvent after an atlas uploads its stitched sprites. */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasMixin {
    @Inject(method = "upload", at = @At("TAIL"))
    private void universalcraft$postAtlasStitched(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        NeoClientEvents.textureAtlasStitched(this);
    }
}
