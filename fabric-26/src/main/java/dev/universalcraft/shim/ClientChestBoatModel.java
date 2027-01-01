package dev.universalcraft.shim;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.boat.BoatModel;

/** Before 1.21.2 the chest variant had a separate model class and layer factory. */
public class ClientChestBoatModel extends BoatModel {
    public ClientChestBoatModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyModel() {
        return BoatModel.createChestBoatModel();
    }
}
