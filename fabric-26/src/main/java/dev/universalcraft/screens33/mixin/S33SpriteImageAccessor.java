package dev.universalcraft.screens33.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteContents.class)
public interface S33SpriteImageAccessor {
    @Accessor("originalImage")
    NativeImage universalcraft$image();
}