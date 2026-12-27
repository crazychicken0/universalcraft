package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * The model block renderer's methods of before 1.21.2 that took a baked model, for old models (rules in
 * models26.rules). 26.4 draws block models into chunk sections and item states only; these draw an old model's quads
 * straight into a vertex consumer, as the old methods did.
 */
public final class ModelsRender {
    private ModelsRender() {}

    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};

    /** renderModel: every quad, tinted quads in the colour given, at the light given. */
    public static void renderModel(ModelBlockRenderer self, PoseStack.Pose pose, VertexConsumer buffer, BlockState state, ModelsBakedModel model,
                                   float r, float g, float b, int light, int overlay) {
        RandomSource random = RandomSource.create();
        for (Direction side : SIDES) {
            random.setSeed(42L);
            for (ModelsBakedQuad q : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                boolean tint = q.isTinted();
                put(pose, buffer, q, tint ? Math.clamp(r, 0.0F, 1.0F) : 1, tint ? Math.clamp(g, 0.0F, 1.0F) : 1, tint ? Math.clamp(b, 0.0F, 1.0F) : 1, light, overlay);
            }
        }
    }

    /**
     * Forge's tesselateBlock with model data and a render type: the quads of that type, sides hidden by neighbours left
     * out if asked, at the light of the block's position. The game's smooth lighting and per-face shade are not
     * applied; tinted quads take the block's colour from the level.
     */
    public static void tesselateBlock(ModelBlockRenderer self, BlockAndTintGetter level, ModelsBakedModel model, BlockState state, BlockPos pos,
                                      PoseStack poseStack, VertexConsumer buffer, boolean checkSides, RandomSource random, long seed, int overlay,
                                      ModelData data, RenderType renderType) {
        int light = level.getBrightness(LightLayer.SKY, pos) << 20 | level.getBrightness(LightLayer.BLOCK, pos) << 4;
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (Direction side : SIDES) {
            if (side != null && checkSides && !Block.shouldRenderFace(state, level.getBlockState(next.setWithOffset(pos, side)), side)) continue;
            random.setSeed(seed);
            for (ModelsBakedQuad q : model.getQuads(state, side, random, data, renderType)) {
                put(poseStack.last(), buffer, q, 1, 1, 1, light, overlay);
            }
        }
    }

    private static void put(PoseStack.Pose pose, VertexConsumer buffer, ModelsBakedQuad q, float r, float g, float b, int light, int overlay) {
        int[] v = q.getVertices();
        Vector3f face = new Vector3f(q.getDirection().getUnitVec3f());
        for (int i = 0; i < 4; i++) {
            int argb = ModelsVertices.argb(v, i);
            int red = (int) (((argb >> 16) & 0xFF) * r), green = (int) (((argb >> 8) & 0xFF) * g), blue = (int) ((argb & 0xFF) * b);
            int own = ModelsVertices.light(v, i);
            int packed = Math.max(light & 0xFFFF, own & 0xFFFF) | Math.max(light >>> 16, own >>> 16) << 16;
            Vector3f n = ModelsVertices.hasNormal(v, i)
                    ? new Vector3f(ModelsVertices.normal(v, i, 0), ModelsVertices.normal(v, i, 1), ModelsVertices.normal(v, i, 2)) : face;
            buffer.addVertex(pose, ModelsVertices.x(v, i), ModelsVertices.y(v, i), ModelsVertices.z(v, i))
                    .setColor(red, green, blue, (argb >>> 24) & 0xFF)
                    .setUv(ModelsVertices.u(v, i), ModelsVertices.v(v, i))
                    .setOverlay(overlay)
                    .setLight(packed)
                    .setNormal(pose, n.x(), n.y(), n.z());
        }
    }
}
