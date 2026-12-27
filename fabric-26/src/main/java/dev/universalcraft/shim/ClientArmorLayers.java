package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/** The copy for 26.4 (rule in client27-26.rules), with Fabric API's ModelLayerRegistry. See the 1.21.10 copy. */
public final class ClientArmorLayers {
    private ClientArmorLayers() { }

    static final ModelLayerLocation PLAYER_OUTER_ARMOR = new ModelLayerLocation(Identifier.fromNamespaceAndPath("universalcraft", "player"), "outer_armor");

    public static ModelLayerLocation playerOuterArmor() {
        return PLAYER_OUTER_ARMOR;
    }

    /** Registers the layer; called while the client starts (Client27Bootstrap). */
    public static void register() {
        ModelLayerRegistry.registerModelLayer(PLAYER_OUTER_ARMOR, () -> LayerDefinition.create(mesh(new CubeDeformation(1.0F)), 64, 32));
    }

    static MeshDefinition mesh(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0.0F);
        PartDefinition root = mesh.getRoot();
        CubeDeformation legs = deformation.extend(-0.1F);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, legs), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, legs), PartPose.offset(1.9F, 12.0F, 0.0F));
        return mesh;
    }
}
