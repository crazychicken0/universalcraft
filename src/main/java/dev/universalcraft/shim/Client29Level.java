package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** World drawing calls of before 1.21.9 (rules in client29.rules). The fabric-26 copy is the one for 26.4. */
public final class Client29Level {
    private Client29Level() {}

    /**
     * LevelRenderer.renderHitOutline(poseStack, consumer, entity, camX, camY, camZ, pos, state): the outline of the
     * block's shape for that entity, at the block's place relative to the camera, black at 40% opacity, as the old
     * game drew it (the shape of the client level, the one the level renderer drew).
     */
    public static void renderHitOutline(LevelRenderer renderer, PoseStack poseStack, VertexConsumer consumer, Entity entity, double camX,
                                        double camY, double camZ, BlockPos pos, BlockState state) {
        ShapeRenderer.renderShape(poseStack, consumer, state.getShape(Minecraft.getInstance().level, pos, CollisionContext.of(entity)),
                pos.getX() - camX, pos.getY() - camY, pos.getZ() - camZ, ARGB.colorFromFloat(0.4F, 0.0F, 0.0F, 0.0F));
    }

    /** new SheetedDecalTextureGenerator(consumer, cameraPose, normalPose, textureScale): the pose is now given whole. */
    public static SheetedDecalTextureGenerator newDecal(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float textureScale) {
        PoseStack stack = new PoseStack();
        stack.last().pose().set(pose);
        stack.last().normal().set(normal);
        return new SheetedDecalTextureGenerator(consumer, stack.last(), textureScale);
    }
}
