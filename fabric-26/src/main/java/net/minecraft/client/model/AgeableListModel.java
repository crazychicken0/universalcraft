package net.minecraft.client.model;

import dev.universalcraft.shim.ClientOldModels;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * 26.4 removed AgeableListModel (its jobs are in QuadrupedModel and the renderers). Old mods still extend it and call
 * its constructors, then read their parts from the root they were given, so this keeps the old shape.
 */
public abstract class AgeableListModel<T extends EntityRenderState> extends EntityModel<T> {
    protected AgeableListModel(boolean scaleHead, float babyYHeadOffset, float babyZHeadOffset) {
        super(ClientOldModels.emptyRoot());
    }

    protected AgeableListModel(ModelPart root, boolean scaleHead, float babyYHeadOffset, float babyZHeadOffset) {
        super(root);
    }

    protected abstract Iterable<ModelPart> headParts();

    protected abstract Iterable<ModelPart> bodyParts();
}
