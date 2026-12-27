package dev.universalcraft.shim;

import dev.universalcraft.models.ModelsEmit;
import dev.universalcraft.models.ModelsLegacyModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/** Static stand-ins for the model members of before 1.21.2 that 26.4 lacks (rules in models26.rules). */
public final class ModelsShims {
    private ModelsShims() {}

    /** ModelBakery.MISSING_MODEL_LOCATION: the missing model's name. */
    public static final Identifier MISSING_MODEL = MissingCuboidModel.LOCATION;

    /** ForgeHooksClient.fillNormal: the face's normal into each vertex, worked out from its corners. */
    public static void fillNormal(int[] vertices, net.minecraft.core.Direction side) {
        ModelsFaceBakery.fillNormal(vertices);
    }

    /** ForgeHooksClient.handleCameraTransforms: the model's own display transform, as Forge applied it. */
    public static ModelsBakedModel handleCameraTransforms(com.mojang.blaze3d.vertex.PoseStack pose, ModelsBakedModel model,
                                                         net.minecraft.world.item.ItemDisplayContext context, boolean leftHand) {
        return model.applyTransform(context, pose, leftHand);
    }

    public static Identifier missingModelLocation() {
        return MISSING_MODEL;
    }

    /**
     * Material.sprite(): the sprite from the atlas the material names. Before 1.21.4 the block atlas held item textures
     * too; 26.4 keeps them in an atlas of their own, so a texture the block atlas lacks is looked for there as well.
     */
    public static TextureAtlasSprite materialSprite(SpriteId material) {
        var atlases = Minecraft.getInstance().getAtlasManager();
        TextureAtlasSprite sprite = atlases.get(material);
        if (isMissing(sprite) && material.atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)) {
            TextureAtlasSprite item = atlases.get(new SpriteId(TextureAtlas.LOCATION_ITEMS, material.texture()));
            if (!isMissing(item)) return item;
        }
        return sprite;
    }

    static boolean isMissing(TextureAtlasSprite sprite) {
        return sprite == null || MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name());
    }

    /** ModelManager.getMissingModel(): the missing model, as an old baked model. */
    public static ModelsBakedModel missingModel(ModelManager models) {
        ModelsBakedModel legacy = ModelsLegacyModels.baked(MISSING_MODEL);
        if (legacy != null) return legacy;
        return ModelsEmit.from26(models.getBlockStateModelSet().missingModel());
    }

    /**
     * Forge's ModelManager.getModel(ResourceLocation): a model baked under its own name, which mods register with
     * ModelEvent.RegisterAdditional. The missing model if there is none, as Forge answered.
     */
    public static ModelsBakedModel getModel(ModelManager models, Identifier id) {
        ModelsBakedModel legacy = ModelsLegacyModels.baked(id);
        return legacy != null ? legacy : missingModel(models);
    }

    /** BakedModel.getParticleIcon() of a game model that is not a mod's. */
    public static TextureAtlasSprite particleIcon(BlockStateModel model) {
        return model.particleMaterial().sprite();
    }
}
