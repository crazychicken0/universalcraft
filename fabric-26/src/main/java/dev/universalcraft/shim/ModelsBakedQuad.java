package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * The BakedQuad of Minecraft 1.20.1 with Forge's additions, which mods made before 1.21.2 get in its place ("<1.21.2
 * class" in models26.rules). 26.4's BakedQuad keeps positions and packed UVs only; this one keeps the old vertex data:
 * four vertices of {@link ModelsVertices#STRIDE} ints each in the old BLOCK format (position, colour, UV, light,
 * normal), which mods read and rewrite in place. {@link dev.universalcraft.models.ModelsEmit} hands it to the game.
 */
public class ModelsBakedQuad {
    protected final int[] vertices;
    protected final int tintIndex;
    protected final Direction direction;
    protected final TextureAtlasSprite sprite;
    protected final boolean shade;
    protected final boolean hasAmbientOcclusion;

    public ModelsBakedQuad(int[] vertices, int tintIndex, Direction direction, TextureAtlasSprite sprite, boolean shade) {
        this(vertices, tintIndex, direction, sprite, shade, true);
    }

    /** Forge's constructor, with ambient occlusion per quad. */
    public ModelsBakedQuad(int[] vertices, int tintIndex, Direction direction, TextureAtlasSprite sprite, boolean shade, boolean hasAmbientOcclusion) {
        this.vertices = vertices;
        this.tintIndex = tintIndex;
        this.direction = direction;
        this.sprite = sprite;
        this.shade = shade;
        this.hasAmbientOcclusion = hasAmbientOcclusion;
    }

    public TextureAtlasSprite getSprite() {
        return sprite;
    }

    public int[] getVertices() {
        return vertices;
    }

    public boolean isTinted() {
        return tintIndex != -1;
    }

    public int getTintIndex() {
        return tintIndex;
    }

    public Direction getDirection() {
        return direction;
    }

    public boolean isShade() {
        return shade;
    }

    public boolean hasAmbientOcclusion() {
        return hasAmbientOcclusion;
    }
}
