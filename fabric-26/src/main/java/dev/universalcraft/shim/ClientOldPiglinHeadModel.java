package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.ARGB;

/**
 * PiglinHeadModel as it was before 1.21.2, for mod classes that extended it (rule "extend" in client30.rules), so that
 * their overrides of the old setupAnim(mouthAnimation, yRot, xRot) and renderToBuffer (see {@link ClientOldDrawn}) are
 * called. Without overrides both do what the old class did: setupAnim poses the head and ears as the game's
 * setupAnim(state) does from the same three values, and renderToBuffer draws the head, the root's only child, which is
 * what the game draws (the root itself has no cubes and no pose of its own). The root is drawn directly here rather
 * than through the game's renderToBuffer, which would come back to this method.
 */
public class ClientOldPiglinHeadModel extends PiglinHeadModel implements ClientOldDrawn {
    public ClientOldPiglinHeadModel(ModelPart root) {
        super(root);
    }

    /** setupAnim(mouthAnimation, yRot, xRot): the game's posing from a state with these values. */
    public void setupAnim(float mouthAnimation, float yRot, float xRot) {
        super.setupAnim(Client30Skulls.state(mouthAnimation, yRot, xRot));
    }

    @Override
    public void setupAnim(SkullModelBase.State state) {
        setupAnim(state.animationPos, state.yRot, state.xRot);
    }

    /** renderToBuffer(poseStack, buffer, light, overlay, red, green, blue, alpha): the head. */
    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        root().render(poseStack, buffer, light, overlay, ARGB.colorFromFloat(alpha, red, green, blue));
    }
}
