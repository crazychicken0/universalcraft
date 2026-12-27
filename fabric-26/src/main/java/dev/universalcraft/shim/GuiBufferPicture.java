package dev.universalcraft.shim;

import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/**
 * What one batch of a {@link GuiBufferSource} drew, as a picture in the GUI: the GUI area [x0, x1) x [y0, y1) its
 * positions cover. {@code slot} tells {@link GuiBufferPictures} which of its textures to draw it into, since several
 * can be in one frame.
 */
public record GuiBufferPicture(List<GuiBufferSource.Op> ops, int slot, int x0, int y0, int x1, int y1,
                               ScreenRectangle scissorArea) implements PictureInPictureRenderState {
    @Override
    public float scale() { return 1f; }

    @Override
    public ScreenRectangle bounds() {
        return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
    }
}
