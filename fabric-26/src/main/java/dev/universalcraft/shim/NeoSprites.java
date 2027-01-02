package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceMetadata;

/** SpriteContents as NeoForge 1.21.1 mods made it. */
public final class NeoSprites {
    private NeoSprites() { }

    /** The metadata held what 26.4 takes as separate, optional parts; a sprite made in code has none of them. */
    public static SpriteContents contents(Identifier name, FrameSize size, NativeImage image, ResourceMetadata metadata) {
        return new SpriteContents(name, size, image);
    }
}
