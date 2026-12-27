package dev.universalcraft.shim;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * The 1.20 sign rendering calls that are gone on 26.4: the sign model layers, the sign texture atlas and the two sign
 * texts. 26.4 has no sign atlas, so a material of the old one is drawn from the texture's own file (see
 * RenderModels.materialBuffer); the old models' texture coordinates span one sign texture, so nothing else changes.
 */
public final class V38Signs {
    /** Stands for Sheets.SIGN_SHEET. */
    public static final Identifier SIGN_SHEET = Identifier.fromNamespaceAndPath("universalcraft", "textures/atlas/signs.png");

    private V38Signs() {
    }

    public static Identifier signSheet() {
        return SIGN_SHEET;
    }

    public static SignText front(SignBlockEntity sign) {
        return sign.getText(SignTextSlot.FRONT);
    }

    public static SignText back(SignBlockEntity sign) {
        return sign.getText(SignTextSlot.BACK);
    }

    public static ModelLayerLocation signModelName(WoodType wood) {
        return layer("sign/", wood);
    }

    public static ModelLayerLocation hangingSignModelName(WoodType wood) {
        return layer("hanging_sign/", wood);
    }

    private static ModelLayerLocation layer(String kind, WoodType wood) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath("universalcraft", kind + wood.name().replace(':', '/')), "main");
    }

    public static ModelPart bakeLayer(BlockEntityRendererProvider.Context context, ModelLayerLocation location) {
        Identifier id = location.model();
        if (id.getNamespace().equals("universalcraft") && id.getPath().startsWith("sign/")) return signLayer().bakeRoot();
        if (id.getNamespace().equals("universalcraft") && id.getPath().startsWith("hanging_sign/")) return hangingSignLayer().bakeRoot();
        return context.bakeLayer(location);
    }

    public static LayerDefinition signLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // Sizes and texture places are what 1.20 sign textures are drawn for.
        float thick = 2.0F, boardWidth = 24.0F, boardHeight = 12.0F, postHeight = 14.0F;
        centred(mesh, "sign", 0, -2.0F - boardHeight, boardWidth, boardHeight, thick);
        centred(mesh, "stick", 14, -2.0F, thick, postHeight, thick);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A box of the mesh's root, centred sideways and in depth, from the height top down (model y grows downwards). */
    private static void centred(MeshDefinition mesh, String name, int textureV, float top, float width, float height, float depth) {
        mesh.getRoot().addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, textureV)
                .addBox(width / -2.0F, top, depth / -2.0F, width, height, depth), PartPose.ZERO);
    }

    public static LayerDefinition hangingSignLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("board", CubeListBuilder.create().texOffs(0, 12).addBox(-7.0F, 0.0F, -1.0F, 14.0F, 10.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("plank", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -6.0F, -2.0F, 16.0F, 2.0F, 4.0F), PartPose.ZERO);
        PartDefinition chains = root.addOrReplaceChild("normalChains", CubeListBuilder.create(), PartPose.ZERO);
        float quarter = (float) (Math.PI / 4);
        chains.addOrReplaceChild("chainL1", CubeListBuilder.create().texOffs(0, 6).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(-5.0F, -6.0F, 0.0F, 0.0F, -quarter, 0.0F));
        chains.addOrReplaceChild("chainL2", CubeListBuilder.create().texOffs(6, 6).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(-5.0F, -6.0F, 0.0F, 0.0F, quarter, 0.0F));
        chains.addOrReplaceChild("chainR1", CubeListBuilder.create().texOffs(0, 6).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(5.0F, -6.0F, 0.0F, 0.0F, -quarter, 0.0F));
        chains.addOrReplaceChild("chainR2", CubeListBuilder.create().texOffs(6, 6).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(5.0F, -6.0F, 0.0F, 0.0F, quarter, 0.0F));
        root.addOrReplaceChild("vChains", CubeListBuilder.create().texOffs(14, 6).addBox(-6.0F, -6.0F, 0.0F, 12.0F, 6.0F, 0.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** BlockEntityRendererProvider.Context.getFont(), now font(). */
    public static net.minecraft.client.gui.Font font(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {
        return context.font();
    }
}
