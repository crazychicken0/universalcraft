package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * ModelLayers.PLAYER_OUTER_ARMOR, gone since 1.21.9 (rule "get" in client27.rules). It was one whole humanoid armour
 * mesh, all parts, with the outer deformation (1.0) that helmets, chestplates and boots were drawn with; the game now
 * keeps a mesh per slot, each with only that slot's parts, so none of them is the old layer. The old layer is
 * registered here under the name universalcraft:player#outer_armor with the mesh it had: the humanoid mesh with that
 * deformation, the legs slightly thinner (by 0.1), as the game still builds its armour meshes before trimming them.
 */
public final class ClientArmorLayers {
    private ClientArmorLayers() { }

    static final ModelLayerLocation PLAYER_OUTER_ARMOR = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("universalcraft", "player"), "outer_armor");

    public static ModelLayerLocation playerOuterArmor() {
        return PLAYER_OUTER_ARMOR;
    }

    /** Registers the layer; called while the client starts (Client27Bootstrap). */
    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(PLAYER_OUTER_ARMOR, () -> LayerDefinition.create(mesh(new CubeDeformation(1.0F)), 64, 32));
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
