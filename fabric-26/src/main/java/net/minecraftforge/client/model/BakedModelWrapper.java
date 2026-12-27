package net.minecraftforge.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsItemOverrides;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

import java.util.List;

/** Forge's base for a model that hands everything to another. */
public abstract class BakedModelWrapper<T extends ModelsBakedModel> implements ModelsBakedModel {
    protected final T originalModel;

    public BakedModelWrapper(T originalModel) {
        this.originalModel = originalModel;
    }

    @Override
    public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return originalModel.getQuads(state, side, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return originalModel.useAmbientOcclusion();
    }

    @Override
    public boolean useAmbientOcclusion(BlockState state) {
        return originalModel.useAmbientOcclusion(state);
    }

    @Override
    public boolean useAmbientOcclusion(BlockState state, RenderType renderType) {
        return originalModel.useAmbientOcclusion(state, renderType);
    }

    @Override
    public boolean isGui3d() {
        return originalModel.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return originalModel.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return originalModel.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return originalModel.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return originalModel.getTransforms();
    }

    @Override
    public ModelsItemOverrides getOverrides() {
        return originalModel.getOverrides();
    }

    @Override
    public ModelsBakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
        return originalModel.applyTransform(context, poseStack, leftHand);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return originalModel.getParticleIcon(data);
    }

    @Override
    public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
        return originalModel.getQuads(state, side, random, data, renderType);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return originalModel.getModelData(level, pos, state, data);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return originalModel.getRenderTypes(state, random, data);
    }

    @Override
    public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
        return originalModel.getRenderTypes(stack, fabulous);
    }

    @Override
    public List<ModelsBakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        return originalModel.getRenderPasses(stack, fabulous);
    }
}
