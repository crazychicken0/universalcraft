package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.models.ClientModels26;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BlockRenderDispatcher of before 26.1 (rule "class" in client26-26.rules). 26.4 draws blocks in chunk sections and
 * through block model render states; what old code did with the dispatcher is to look models up and draw them into a
 * buffer itself, which these do with the old models ({@link ModelsRender} draws them).
 */
public class ClientBlockRenderDispatcher {
    static final ClientBlockRenderDispatcher INSTANCE = new ClientBlockRenderDispatcher();
    private final ClientBlockModelShaper shaper = new ClientBlockModelShaper();
    private volatile ModelBlockRenderer modelRenderer;

    ClientBlockRenderDispatcher() {
    }

    /** getBlockModel(state) */
    public ModelsBakedModel getBlockModel(BlockState state) {
        return ClientModels26.blockModel(state);
    }

    /** getBlockModelShaper() */
    public ClientBlockModelShaper getBlockModelShaper() {
        return shaper;
    }

    /**
     * getModelRenderer(): a model block renderer of the game. Old code only calls renderModel and tesselateBlock on it
     * with an old model, which {@link ModelsRender} answers.
     */
    public ModelBlockRenderer getModelRenderer() {
        ModelBlockRenderer r = modelRenderer;
        if (r == null) modelRenderer = r = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
        return r;
    }

    /**
     * renderBreakingTexture(state, pos, level, poseStack, buffer): the block's model into the breaking-texture buffer,
     * sides hidden by neighbours left out, as Forge drew it (model data of the block's position, no overlay).
     */
    public void renderBreakingTexture(BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack poseStack, VertexConsumer buffer) {
        if (state.getRenderShape() != RenderShape.MODEL) return;
        ModelsBakedModel model = getBlockModel(state);
        long seed = state.getSeed(pos);
        ModelsRender.tesselateBlock(getModelRenderer(), level, model, state, pos, poseStack, buffer, true, RandomSource.create(), seed,
                OverlayTexture.NO_OVERLAY, model.getModelData(level, pos, state, ClientModels26.modelData(level, pos)), null);
    }

    /** renderSingleBlock(state, pose, buffers, light, overlay): the block's model on its own, as held or carried blocks are drawn. */
    public void renderSingleBlock(BlockState state, PoseStack poseStack, RenderBuffers buffers, int light, int overlay) {
        if (state.getRenderShape() != RenderShape.MODEL) return;
        ModelsBakedModel model = getBlockModel(state);
        RandomSource random = RandomSource.create();
        for (int i = -1; i < 6; i++) {
            net.minecraft.core.Direction side = i < 0 ? null : net.minecraft.core.Direction.from3DDataValue(i);
            random.setSeed(42L);
            for (ModelsBakedQuad quad : model.getQuads(state, side, random)) {
                VertexConsumer buffer = buffers.getBuffer(
                        dev.universalcraft.models.ModelsEmit.toVanilla(quad).materialInfo().itemRenderType());
                ModelsRender.putBulkData(buffer, poseStack.last(), quad, 1, 1, 1, light, overlay);
            }
        }
    }
}
