package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.NativeImage;
import dev.universalcraft.mixin.neo26.client.NativeImageWriteAccess;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.channels.Channels;

/** The old in-memory PNG writer and ABGR blending used by runtime resource generators. */
public final class NativeImages26 {
    private NativeImages26() {}

    public static byte[] png(NativeImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var sink = Channels.newChannel(bytes)) {
            if (!((NativeImageWriteAccess) (Object) image).universalcraft$writePng(sink)) {
                throw new IOException("Could not encode native image as PNG");
            }
        }
        return bytes.toByteArray();
    }

    public static int pixelAbgr(NativeImage image, int x, int y) {
        return swapRedBlue(image.getPixel(x, y));
    }

    private static int swapRedBlue(int color) {
        return (color & 0xff00ff00) | ((color >>> 16) & 0xff) | ((color & 0xff) << 16);
    }

    public static void blend(NativeImage image, int x, int y, int source) {
        if (image.format() != NativeImage.Format.RGBA) {
            throw new UnsupportedOperationException("Can only blend pixels in RGBA images");
        }
        image.setPixelABGR(x, y, blendAbgr(pixelAbgr(image, x, y), source));
    }

    static int blendAbgr(int destination, int source) {
        float alpha = (source >>> 24) / 255.0F;
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            float from = ((source >>> shift) & 255) / 255.0F;
            float to = ((destination >>> shift) & 255) / 255.0F;
            int value = (int) (Math.min(1.0F, from * alpha + to * (1.0F - alpha)) * 255.0F);
            result |= value << shift;
        }
        return result;
    }
}
