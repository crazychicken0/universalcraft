package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

/**
 * Draws {@link GuiBufferPicture}s: what old mods wrote into a GUI buffer source, through the render types they wrote
 * it for, into a texture with depth that the game then blits into the GUI.
 *
 * <p>The texture covers the picture's GUI area at the GUI scale, with y down, the same orthographic setup as the GUI
 * of before 26.1 (whose depth range was z from -10000 to 10000, larger z nearer; the picture's is -1000 to 1000, so z is
 * scaled by a tenth, which keeps the order). Before 26.1 the game set up the 3D-item lighting for the GUI, so that is
 * the lighting here.
 *
 * <p>The game keeps one renderer per kind of picture, and each renderer draws into one texture; a frame can hold
 * several of these pictures, so this one hands each to a renderer of its own, by the picture's slot.
 */
public final class GuiBufferPictures extends PictureInPictureRenderer<GuiBufferPicture> {
    private static final float Z_SCALE = 0.1f;
    private static int next;
    private final List<Slot> slots = new ArrayList<>();

    /** The slot for the next picture of this frame. */
    static int nextSlot() { return next++; }

    /** The frame's GUI was drawn: its pictures' slots are free again. */
    public static void endFrame() { next = 0; }

    @Override
    public void prepare(GuiBufferPicture picture, GuiRenderState state, FeatureRenderDispatcher dispatcher, int guiScale) {
        while (slots.size() <= picture.slot()) slots.add(new Slot());
        slots.get(picture.slot()).prepare(picture, state, dispatcher, guiScale);
    }

    @Override
    public Class<GuiBufferPicture> getRenderStateClass() { return GuiBufferPicture.class; }

    @Override
    protected void renderToTexture(GuiBufferPicture picture, PoseStack pose, SubmitNodeCollector collector) {
        throw new IllegalStateException("drawn by the slot renderers");
    }

    @Override
    protected String getTextureLabel() { return "UniversalCraft old GUI buffers"; }

    @Override
    public void close() {
        slots.forEach(Slot::close);
        slots.clear();
        super.close();
    }

    /** From the GUI space a picture's positions are in to its texture's pixels. */
    static Matrix4f toTexture(GuiBufferPicture picture, int guiScale, Matrix3x2f correction) {
        Matrix4f placed = new Matrix4f(
                correction.m00, correction.m01, 0, 0,
                correction.m10, correction.m11, 0, 0,
                0, 0, 1, 0,
                correction.m20, correction.m21, 0, 1);
        return new Matrix4f()
                .translate(-picture.x0() * guiScale, -picture.y0() * guiScale, 0)
                .scale(guiScale, guiScale, Z_SCALE)
                .mul(placed);
    }

    static final class Slot extends PictureInPictureRenderer<GuiBufferPicture> {
        @Override
        public Class<GuiBufferPicture> getRenderStateClass() { return GuiBufferPicture.class; }

        @Override
        protected void renderToTexture(GuiBufferPicture picture, PoseStack given, SubmitNodeCollector collector) {
            Minecraft mc = Minecraft.getInstance();
            mc.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
            int guiScale = mc.gameRenderer.gameRenderState().windowRenderState.guiScale;
            for (GuiBufferSource.Op op : picture.ops()) {
                Matrix4f m = toTexture(picture, guiScale, op.correction());
                if (op instanceof GuiBufferSource.Geometry geo) {
                    if (geo.vertices().count == 0) continue;
                    collector.submitCustomGeometry(new PoseStack(), geo.type(),
                            (p, out) -> geo.vertices().replay(new GuiBufferSource.Placed(out, m)));
                } else if (op instanceof GuiBufferSource.MapDraw map) {
                    PoseStack pose = new PoseStack();
                    pose.last().pose().set(m.mul(map.pose()));
                    mc.getMapRenderer().submit(map.map(), pose, collector, map.active(), map.light());
                }
            }
        }

        @Override
        protected String getTextureLabel() { return "UniversalCraft old GUI buffers"; }
    }
}
