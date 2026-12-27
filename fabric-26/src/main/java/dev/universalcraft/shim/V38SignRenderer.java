package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * SignRenderer as it was in 1.20: a mod's sign renderer extends this instead (rule in play38-26.rules) and draws its
 * board and its text itself through the old render method. 26.4 draws a board as a block model and has none of these
 * methods. The defaults below are the values and the transform of the old vanilla renderer. A subclass that does not
 * override render draws nothing here; S33Renderers then takes the game's own sign renderer for it.
 */
public class V38SignRenderer implements RenderOldBlockEntity<SignBlockEntity> {
    private static final Vec3 TEXT_OFFSET = new Vec3(0.0, 0.3333333432674408, 0.046666666865348816);

    private final Font font;

    public V38SignRenderer(BlockEntityRendererProvider.Context context) {
        font = context.font();
    }

    /** render(SignBlockEntity, float, PoseStack, MultiBufferSource, int, int), which mods override. */
    public void render(SignBlockEntity sign, float partialTick, PoseStack pose, RenderBuffers buffers, int light, int overlay) {
        C27Render.once("signSuper:" + getClass().getName(), getClass().getName() + " asks the old sign renderer for its board and text, which are not drawn");
    }

    /** The erased render(BlockEntity, ...): mods' classes override it with their own bridge. */
    @Override
    public void submit(net.minecraft.world.level.block.entity.BlockEntity entity, float partialTick, PoseStack pose, RenderBuffers buffers,
                       int light, int overlay) {
        render((SignBlockEntity) entity, partialTick, pose, buffers, light, overlay);
    }

    public boolean universalcraft$drawsItself() {
        for (Class<?> c = getClass(); c != V38SignRenderer.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                if ((m.getName().equals("render") || m.getName().equals("submit")) && m.getParameterCount() == 6) return true;
            }
        }
        return false;
    }

    public float getSignModelRenderScale() {
        return 0.6666667F;
    }

    public float getSignTextRenderScale() {
        return 0.6666667F;
    }

    public Vec3 getTextOffset() {
        return TEXT_OFFSET;
    }

    public Font universalcraft$font() {
        return font;
    }

    /** translateSign(PoseStack, yRot, state). */
    public void translateBase(PoseStack pose, float yRot, BlockState state) {
        float scale = getSignModelRenderScale();
        pose.translate(0.5F, 0.75F * scale, 0.5F);
        pose.rotate(Axis.YP.rotationDegrees(-yRot));
        if (!(state.getBlock() instanceof StandingSignBlock)) {
            pose.translate(0.0F, -0.3125F, -0.4375F);
        }
    }
}
