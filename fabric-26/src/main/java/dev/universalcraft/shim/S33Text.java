package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

/**
 * Font.drawInBatch of before 26.1. Text of an old renderer goes to the frame's collector; text of an old tooltip part
 * is drawn on the GUI ({@link Gui}). Other buffers cannot take text here, which is logged once.
 */
public final class S33Text {
    private static boolean said;

    private S33Text() {
    }

    /** The "buffers" an old tooltip part is given to write its text into. */
    public static final class Gui extends RenderBufferSource {
        private final GuiGraphicsExtractor graphics;

        public Gui(GuiGraphicsExtractor graphics) {
            this.graphics = graphics;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer getBuffer(RenderType type) {
            throw new UnsupportedOperationException("UniversalCraft: only text can be drawn into a tooltip's buffers");
        }

        @Override
        public void endBatch() {
        }

        @Override
        public void endBatch(RenderType type) {
        }

        @Override
        public void endLastBatch() {
        }
    }

    public static int draw(Font font, Component text, float x, float y, int color, boolean shadow, Matrix4f pose,
            RenderBuffers buffers, Font.DisplayMode mode, int background, int light) {
        return submit(font, text.getVisualOrderText(), x, y, color, shadow, pose, buffers, mode, background, light, 0);
    }

    public static int drawString(Font font, String text, float x, float y, int color, boolean shadow, Matrix4f pose,
            RenderBuffers buffers, Font.DisplayMode mode, int background, int light) {
        return submit(font, Component.literal(text).getVisualOrderText(), x, y, color, shadow, pose, buffers, mode, background, light, 0);
    }

    public static int drawSequence(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow,
            Matrix4f pose, RenderBuffers buffers, Font.DisplayMode mode, int background, int light) {
        return submit(font, text, x, y, color, shadow, pose, buffers, mode, background, light, 0);
    }

    public static void outline(Font font, FormattedCharSequence text, float x, float y, int color, int outline, Matrix4f pose,
            RenderBuffers buffers, int light) {
        submit(font, text, x, y, color, false, pose, buffers, Font.DisplayMode.NORMAL, 0, light, opaque(outline));
    }

    /** As the old font did: a colour with no alpha at all is opaque. */
    private static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    private static int submit(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, Matrix4f pose,
            RenderBuffers buffers, Font.DisplayMode mode, int background, int light, int outline) {
        int end = (int) x + font.width(text) + (shadow ? 1 : 0);
        if (buffers instanceof Gui gui) {
            gui.graphics.text(font, text, (int) x, (int) y, opaque(color), shadow);
        } else if (buffers instanceof RenderCapture capture) {
            PoseStack stack = new PoseStack();
            stack.mulPose(pose);
            capture.collector().submitText(stack, x, y, text, shadow, mode, light, opaque(color), background, outline);
        } else if (!said) {
            said = true;
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: text drawn into {} is left out",
                    buffers == null ? "no buffers" : buffers.getClass().getName());
        }
        return end;
    }
}