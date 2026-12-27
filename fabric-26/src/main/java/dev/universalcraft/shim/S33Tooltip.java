package dev.universalcraft.shim;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.joml.Matrix4f;

/**
 * ClientTooltipComponent of before 1.21.2 ("implement" rule in screens33-26.rules). A part that fails is left empty and
 * logged once; the tooltip and the game go on.
 */
public interface S33Tooltip extends ClientTooltipComponent {
    int getHeight();

    /** renderText, under the name it has after translation. */
    default void extractText(Font font, int x, int y, Matrix4f pose, RenderBufferSource buffers) {
    }

    /** renderImage, under the name it has after translation. */
    default void extractImage(Font font, int x, int y, GuiGraphicsExtractor graphics) {
    }

    @Override
    default int getHeight(Font font) {
        try {
            return getHeight();
        } catch (Throwable t) {
            S33Guard.failed("tooltip part", this, t);
            return 0;
        }
    }

    @Override
    default void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        try {
            // The GUI's own transform is applied when it draws, so the old pose is where the text goes unchanged.
            extractText(font, x, y, new Matrix4f(), new S33Text.Gui(graphics));
        } catch (Throwable t) {
            S33Guard.failed("tooltip part", this, t);
        }
    }

    @Override
    default void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        try {
            extractImage(font, x, y, graphics);
        } catch (Throwable t) {
            S33Guard.failed("tooltip part", this, t);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}