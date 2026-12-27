package dev.universalcraft.shim;

import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.model.geom.ModelPart;

import java.util.List;
import java.util.Map;

/**
 * SkullModelBase as it was before 1.21.2, for mod classes that extended it (rule "extend" in client30.rules). The old
 * class was made with no arguments and had two abstract methods: setupAnim(mouthAnimation, yRot, xRot) and the old
 * Model.renderToBuffer (see {@link ClientOldDrawn}). Now a skull model is made from its root part and posed from a
 * state holding the same three values, which the game fills as the old SkullBlockRenderer passed them (the mouth
 * animation, the rotation, and zero). So setupAnim(state) calls the old setupAnim with the state's values, and the
 * game's renderToBuffer goes to the old one. The root is empty and never drawn. The copy for 26.4, with the
 * names the old methods have after translation.
 */
public abstract class ClientOldSkullModel extends SkullModelBase implements ClientOldDrawn {
    protected ClientOldSkullModel() {
        super(new ModelPart(List.of(), Map.of()));
    }

    /** setupAnim(mouthAnimation, yRot, xRot) */
    public abstract void setupAnim(float mouthAnimation, float yRot, float xRot);

    @Override
    public void setupAnim(SkullModelBase.State state) {
        setupAnim(state.animationPos, state.yRot, state.xRot);
    }
}
