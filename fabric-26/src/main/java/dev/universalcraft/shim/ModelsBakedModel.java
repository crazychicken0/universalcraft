package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

import java.util.List;

/**
 * BakedModel as mods made before 1.21.2 knew it, with the methods Forge 1.20.1 added (IForgeBakedModel). 26.4 has no
 * such thing: its block models are BlockStateModel, a different interface under the old class's number, and items have
 * ItemModel. Mods' baked models are these; {@link dev.universalcraft.models.ModelsBlockModel26} and
 * {@link dev.universalcraft.models.ModelsItemModel26} draw them in the game. The defaults are Forge's.
 */
public interface ModelsBakedModel {
    List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random);

    boolean useAmbientOcclusion();

    boolean isGui3d();

    boolean usesBlockLight();

    boolean isCustomRenderer();

    TextureAtlasSprite getParticleIcon();

    ItemTransforms getTransforms();

    ModelsItemOverrides getOverrides();

    // ---- Forge ----

    default List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
        return getQuads(state, side, random);
    }

    default boolean useAmbientOcclusion(BlockState state) {
        return useAmbientOcclusion();
    }

    default boolean useAmbientOcclusion(BlockState state, RenderType renderType) {
        return useAmbientOcclusion(state);
    }

    /** Forge applied the display transform for the context to the pose and drew this model. */
    default ModelsBakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
        getTransforms().getTransform(context).apply(leftHand, poseStack.last());
        // 26.4's apply ends by centring the model; in 1.20.1 the item renderer did that itself, after this.
        poseStack.translate(0.5F, 0.5F, 0.5F);
        return this;
    }

    default ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        // NeoForge's old BlockAndTintGetter maps to the broader interface, including in model overrides.
        return getModelData((BlockAndLightGetter) level, pos, state, data);
    }

    default ModelData getModelData(BlockAndLightGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data;
    }

    default TextureAtlasSprite getParticleIcon(ModelData data) {
        return getParticleIcon();
    }

    /**
     * Forge's default answered the layer registered for the block with ItemBlockRenderTypes, which 26.4 no longer has: it
     * puts each quad in the layer its texture needs. The default set here holds one null type, which asks for all
     * quads and lets each find its layer that way.
     */
    default ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return ChunkRenderTypeSet.MATERIAL;
    }

    /** As for blocks: null lets the game pick the item render type each quad's texture needs. */
    default List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
        return java.util.Collections.singletonList(null);
    }

    default List<ModelsBakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        return List.of(this);
    }
}
