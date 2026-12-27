package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A model of a mod made before 1.21 that draws itself: Model.renderToBuffer(poseStack, buffer, light, overlay, r, g, b,
 * a) was abstract and every model implemented it. Since 1.21 the game's renderToBuffer is final and draws the model's
 * root part. The stand-ins that old models extend ({@link ClientOldModel}, {@link ClientOldSkullModel},
 * {@link ClientOldPiglinHeadModel}) implement this, and Client30ModelMixin hands the game's renderToBuffer of such a
 * model to the old method, with the packed colour split into the four floats the old method was given. The method is
 * declared under its intermediary name.
 */
public interface ClientOldDrawn {
    /** renderToBuffer(poseStack, buffer, light, overlay, red, green, blue, alpha) */
    void method_2828(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha);
}
