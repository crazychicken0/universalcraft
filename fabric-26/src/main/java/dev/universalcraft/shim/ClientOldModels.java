package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The copy for 26.4, where a pose stack is rotated through its last pose and locations are Identifiers. See the 1.21.10 copy. */
public final class ClientOldModels {
    private ClientOldModels() {
    }

    /** The old HumanoidArmorLayer.ARMOR_LOCATION_CACHE; since 1.21.2 the game reads no such cache, so it is only the mods'. */
    private static final Map<String, Identifier> ARMOR_LOCATIONS = new HashMap<>();

    /** 1.21.1 models draw their own parts in the packed-colour renderToBuffer override. */
    public static net.minecraft.client.model.geom.ModelPart emptyRoot() {
        return new net.minecraft.client.model.geom.ModelPart(List.of(), Map.of());
    }

    /** Old boat renderers picked the wood at draw time. Start them with the standard hull of the requested type. */
    public static net.minecraft.client.model.geom.ModelLayerLocation boatLayer(boolean chest) {
        return chest ? net.minecraft.client.model.geom.ModelLayers.OAK_CHEST_BOAT : net.minecraft.client.model.geom.ModelLayers.OAK_BOAT;
    }

    /**
     * CustomHeadLayer.translateToHead(poseStack, isVillager) as it was before 1.21.2 (it now takes the head's transforms):
     * down by a quarter block, turned around, scaled by 0.625 and flipped, and for a villager up by 0.1875.
     */
    public static void translateToHead(PoseStack poseStack, boolean villager) {
        poseStack.translate(0.0F, -0.25F, 0.0F);
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.625F, -0.625F, -0.625F);
        if (villager) poseStack.translate(0.0F, 0.1875F, 0.0F);
    }

    /** HumanoidArmorLayer.ARMOR_LOCATION_CACHE */
    public static Map<String, Identifier> armorLocationCache() {
        return ARMOR_LOCATIONS;
    }

    /** EntityRendererProvider.Context.getModelManager(), gone in 26.4. */
    /** The old Context.getModelManager(): the receiver is still on the stack, so it is taken here. */
    public static ModelManager modelManager(EntityRendererProvider.Context context) {
        return Minecraft.getInstance().getModelManager();
    }

    /** The cache CustomHeadLayer now takes in place of the old hand renderer argument. */
    public static PlayerSkinRenderCache skinCache() {
        return Minecraft.getInstance().playerSkinRenderCache();
    }

    private static EquipmentLayerRenderer equipmentRenderer;

    /** Keeps the one renderer provider makes, for HumanoidArmorLayer constructors old mods call. */
    public static void capture(EntityRendererProvider.Context context) {
        equipmentRenderer = context.getEquipmentRenderer();
    }

    public static EquipmentLayerRenderer equipmentRenderer() {
        return equipmentRenderer;
    }

    /** The old HumanoidArmorLayer took a model and an armour model; 26.4 takes a set of four slots. */
    public static ArmorModelSet<HumanoidModel<?>> armorSet(HumanoidModel<?> model, HumanoidModel<?> armorModel) {
        return new ArmorModelSet<>(model, model, armorModel, armorModel);
    }

    /** The old GraphicsMode.getId(): 26.4's GraphicsPreset numbers FAST, FANCY, FABULOUS in the same order. */
    public static int graphicsPresetId(GraphicsPreset preset) {
        return preset.ordinal();
    }

    /** HumanoidModel.setAllVisible(visible), gone in 26.1: the seven parts it set. */
    public static void setAllVisible(HumanoidModel<?> model, boolean visible) {
        model.head.visible = visible;
        model.hat.visible = visible;
        model.body.visible = visible;
        model.rightArm.visible = visible;
        model.leftArm.visible = visible;
        model.rightLeg.visible = visible;
        model.leftLeg.visible = visible;
    }
}
