package dev.universalcraft.shim;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** SignRenderer.SignModel of 1.20: the board and the stick of a standing or wall sign. */
public class V38SignModel extends Model.Simple {
    public final ModelPart root;
    public final ModelPart stick;

    public V38SignModel(ModelPart part) {
        super(part, RenderTypes::entityCutout);
        root = part;
        stick = part.getChild("stick");
    }
}
