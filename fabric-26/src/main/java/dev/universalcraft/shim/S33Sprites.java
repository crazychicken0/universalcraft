package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.NativeImage;
import dev.universalcraft.screens33.mixin.S33SpriteImageAccessor;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;

import java.util.stream.IntStream;

/** What old model code asked of sprites and directions (screens33-26.rules). */
public final class S33Sprites {
    private S33Sprites() {
    }

    /**
     * getPixelRGBA(frame, x, y): the old order of the channels, red lowest. Frames lie in rows, as many as fit the image's
     * width. A sprite without animation has one picture whatever the frame: its only "unique frame" is number 1.
     */
    public static int pixel(TextureAtlasSprite sprite, int frame, int x, int y) {
        SpriteContents contents = sprite.contents();
        NativeImage image = ((S33SpriteImageAccessor) contents).universalcraft$image();
        if (sprite.isAnimated()) {
            int inRow = Math.max(1, image.getWidth() / contents.width());
            x += frame % inRow * contents.width();
            y += frame / inRow * contents.height();
        }
        return ARGB.toABGR(image.getPixel(x, y));
    }

    /** uvShrinkRatio(): four over the size of the atlas, worked out from the sprite's own place in it. */
    public static float uvShrinkRatio(TextureAtlasSprite sprite) {
        float wide = sprite.contents().width() / (sprite.getU1() - sprite.getU0());
        float high = sprite.contents().height() / (sprite.getV1() - sprite.getV0());
        return 4.0F / Math.max(wide, high);
    }

    public static IntStream uniqueFrames(SpriteContents contents) {
        return contents.getUniqueFrames().intStream();
    }

    public static Direction rotate(Matrix4f matrix, Direction direction) {
        return Direction.rotate(matrix, direction);
    }
}