package dev.universalcraft.shim;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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
        ModelPart legacy = legacyLayer(location);
        if (legacy != null) return legacy;
        return context.bakeLayer(location);
    }

    /** Same, for entity renderers (Quark's glass item frame bakes the banner layer there). */
    public static ModelPart bakeEntityLayer(EntityRendererProvider.Context context, ModelLayerLocation location) {
        ModelPart legacy = legacyLayer(location);
        if (legacy != null) return legacy;
        return context.bakeLayer(location);
    }

    /**
     * 26.4 split the banner flag and the player hat into other layers (the hat now hangs under the head). Old mods
     * look these parts up directly on the banner and player roots, so they get the old flat layers.
     */
    private static ModelPart legacyLayer(ModelLayerLocation location) {
        if (location.equals(ModelLayers.STANDING_BANNER)) return bannerLayer(true).bakeRoot();
        if (location.equals(ModelLayers.WALL_BANNER)) return bannerLayer(false).bakeRoot();
        if (location.equals(ModelLayers.PLAYER)) return legacyPlayerLayer(false).bakeRoot();
        if (location.equals(ModelLayers.PLAYER_SLIM)) return legacyPlayerLayer(true).bakeRoot();
        return null;
    }

    /** The banner layer as it was before 26.4: flag, bar and (standing only) pole on the root. */
    public static LayerDefinition bannerLayer(boolean standing) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        if (standing) root.addOrReplaceChild("pole", CubeListBuilder.create().texOffs(44, 0).addBox(-1.0F, -30.0F, -1.0F, 2.0F, 42.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(0, 42).addBox(-10.0F, -32.0F, -1.0F, 20.0F, 2.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("flag", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, 0.0F, -2.0F, 20.0F, 40.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The old player layer with hat, sleeves, pants, jacket, cloak and ear on the root (Supplementaries' statue). */
    public static LayerDefinition legacyPlayerLayer(boolean slim) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, CubeDeformation.NONE), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, CubeDeformation.NONE), PartPose.ZERO);
        float armWidth = slim ? 3.0F : 4.0F;
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, armWidth, 12.0F, 4.0F, CubeDeformation.NONE), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -2.0F, armWidth, 12.0F, 4.0F, CubeDeformation.NONE), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, CubeDeformation.NONE), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, CubeDeformation.NONE), PartPose.offset(1.9F, 12.0F, 0.0F));
        CubeDeformation over = new CubeDeformation(0.25F);
        root.addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(40, 32).mirror().addBox(-1.0F, -2.0F, -2.0F, armWidth, 12.0F, 4.0F, over), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, armWidth, 12.0F, 4.0F, over), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_pants", CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, over), PartPose.offset(1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("right_pants", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, over), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, over), PartPose.ZERO);
        root.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F, CubeDeformation.NONE), PartPose.offset(0.0F, 0.0F, 2.0F));
        root.addOrReplaceChild("ear", CubeListBuilder.create().texOffs(24, 0).addBox(-3.0F, 0.0F, -1.0F, 6.0F, 6.0F, 1.0F, CubeDeformation.NONE), PartPose.offset(0.0F, -6.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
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
