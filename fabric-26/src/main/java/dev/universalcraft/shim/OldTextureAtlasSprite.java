package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** TextureAtlasSprite as mods extended it before it took a padding (rule "extend" in neo1211-26.rules). */
public class OldTextureAtlasSprite extends TextureAtlasSprite {
    protected OldTextureAtlasSprite(Identifier atlas, SpriteContents contents, int atlasWidth, int atlasHeight, int x, int y) {
        super(atlas, contents, atlasWidth, atlasHeight, x, y, 0);
    }
}
