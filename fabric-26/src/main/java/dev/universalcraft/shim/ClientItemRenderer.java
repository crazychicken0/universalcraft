package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.models.ClientModels26;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * ItemRenderer of before 26.1 (rule "class" in client26-26.rules), which 26.4 no longer has: items are resolved into
 * an {@link ItemStackRenderState} by the ItemModelResolver and submitted to the frame's collector. One instance stands
 * for the game's item renderer.
 *
 * <p>Drawing into the buffers UniversalCraft gives old renderers ({@link RenderCapture}) submits the item as 26.4 draws
 * it, so every item model, special renderer and glint is drawn as the game would. Drawing into buffers a mod made
 * itself (a mod's own {@link RenderBuffers}, which may recolour or retype what is drawn) draws the model's quads into
 * them as the old renderer did: its render passes and types, each tinted quad in the item colour of its tint index.
 */
public class ClientItemRenderer {
    static final ClientItemRenderer INSTANCE = new ClientItemRenderer();
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};

    private final ClientItemModelShaper shaper = new ClientItemModelShaper();

    /**
     * getArmorFoilBuffer(buffers, type, noEntity, foil), which old armour models ask for their buffer. 26.4 draws an
     * enchantment's glint with render types of its own per texture (T40Glint).
     */
    public static com.mojang.blaze3d.vertex.VertexConsumer getArmorFoilBuffer(RenderBuffers buffers,
            net.minecraft.client.renderer.rendertype.RenderType type, boolean noEntity, boolean foil) {
        if (foil) {
            net.minecraft.client.renderer.rendertype.RenderType glint = T40Glint.glint(type);
            if (glint != null) return buffers.getBuffer(glint);
            C27Render.once("armorFoil", "enchanted armour drawn with a render type of the mod's own has no glint");
        }
        return buffers.getBuffer(type);
    }

    /** getFoilBuffer(buffers, type, isItem, foil): as for armour, with glint where 26.4 has one for the type. */
    public static com.mojang.blaze3d.vertex.VertexConsumer getFoilBuffer(RenderBuffers buffers,
            net.minecraft.client.renderer.rendertype.RenderType type, boolean isItem, boolean foil) {
        return getArmorFoilBuffer(buffers, type, false, foil);
    }

    protected ClientItemRenderer() {
    }

    /** getItemModelShaper() */
    public ClientItemModelShaper getItemModelShaper() {
        return shaper;
    }

    /** getModel(stack, level, entity, seed): the stack's model with its overrides resolved. */
    public ModelsBakedModel getModel(ItemStack stack, Level level, LivingEntity entity, int seed) {
        return ClientModels26.itemModel(stack, level, entity, seed, true);
    }

    /** renderStatic(stack, context, light, overlay, poseStack, buffers, level, seed), without an entity. */
    public void renderStatic(ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack poseStack, RenderBuffers buffers,
                             Level level, int seed) {
        if (stack.isEmpty()) return;
        if (buffers instanceof RenderCapture capture) {
            ItemStackRenderState state = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, level, null, seed);
            state.submit(poseStack, capture.collector(), light, overlay, 0);
            return;
        }
        render(stack, context, false, poseStack, buffers, light, overlay, getModel(stack, level, null, seed));
    }

    /** render(stack, context, leftHand, poseStack, buffers, light, overlay, model): the model's display transform applied first. */
    public void render(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack poseStack, RenderBuffers buffers, int light,
                       int overlay, ModelsBakedModel model) {
        if (stack.isEmpty()) return;
        if (buffers instanceof RenderCapture capture && ClientModels26.isStacksOwn(model, stack)) {
            // The stack's own model: drawn as 26.4 draws the stack, display transform and all.
            ItemStackRenderState state = new ItemStackRenderState();
            ClientModels26.resolve(state, stack, context, leftHand);
            state.submit(poseStack, capture.collector(), light, overlay, 0);
            return;
        }
        poseStack.pushPose();
        ModelsBakedModel drawn = model.applyTransform(context, poseStack, leftHand);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        if (!drawn.isCustomRenderer()) {
            boolean foil = stack.hasFoil();
            for (ModelsBakedModel pass : drawn.getRenderPasses(stack, true)) {
                for (RenderType type : pass.getRenderTypes(stack, true)) {
                    drawQuads(pass, stack, light, overlay, poseStack, buffers, type, foil);
                }
            }
        }
        poseStack.popPose();
    }

    /** renderModelLists(model, stack, light, overlay, poseStack, buffer): every quad, tinted quads in the item's colour. */
    public void renderModelLists(ModelsBakedModel model, ItemStack stack, int light, int overlay, PoseStack poseStack, VertexConsumer buffer) {
        RandomSource random = RandomSource.create();
        for (Direction side : SIDES) {
            random.setSeed(42L);
            for (ModelsBakedQuad q : model.getQuads(null, side, random)) put(poseStack.last(), buffer, q, model, stack, light, overlay);
        }
    }

    /**
     * The quads of one render type. Where the model leaves the type to each quad's texture (a null type), the quad goes
     * to the item sheet 26.4 draws that texture with: the block or item atlas, cut out or translucent, with glint.
     */
    private void drawQuads(ModelsBakedModel model, ItemStack stack, int light, int overlay, PoseStack poseStack, RenderBuffers buffers,
                           RenderType type, boolean foil) {
        RandomSource random = RandomSource.create();
        for (Direction side : SIDES) {
            random.setSeed(42L);
            for (ModelsBakedQuad q : model.getQuads(null, side, random, ModelData.EMPTY, type)) {
                RenderType t = type != null ? type : sheet(q.getSprite(), foil);
                put(poseStack.last(), buffers.getBuffer(t), q, model, stack, light, overlay);
            }
        }
    }

    static RenderType sheet(TextureAtlasSprite sprite, boolean foil) {
        boolean blocks = sprite == null || sprite.atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS);
        boolean translucent = sprite != null && ChunkSectionLayer.byTransparency(sprite.contents().transparency()) == ChunkSectionLayer.TRANSLUCENT;
        if (blocks) {
            if (translucent) return foil ? Sheets.translucentBlockItemGlintSheet() : Sheets.translucentBlockItemSheet();
            return foil ? Sheets.cutoutBlockItemGlintSheet() : Sheets.cutoutBlockItemSheet();
        }
        if (translucent) return foil ? Sheets.translucentItemGlintSheet() : Sheets.translucentItemSheet();
        return foil ? Sheets.cutoutItemGlintSheet() : Sheets.cutoutItemSheet();
    }

    /** One quad as the old renderer's putBulkData wrote it, its colour multiplied by the tint of its index. */
    private static void put(PoseStack.Pose pose, VertexConsumer buffer, ModelsBakedQuad q, ModelsBakedModel model, ItemStack stack, int light, int overlay) {
        int tint = q.isTinted() ? ClientModels26.itemTint(model, stack, q.getTintIndex()) : -1;
        float r = ((tint >> 16) & 0xFF) / 255.0F, g = ((tint >> 8) & 0xFF) / 255.0F, b = (tint & 0xFF) / 255.0F;
        int[] v = q.getVertices();
        Vector3f face = new Vector3f(q.getDirection().getUnitVec3f());
        for (int i = 0; i < 4; i++) {
            int argb = ModelsVertices.argb(v, i);
            int own = ModelsVertices.light(v, i);
            int packed = Math.max(light & 0xFFFF, own & 0xFFFF) | Math.max(light >>> 16, own >>> 16) << 16;
            Vector3f n = ModelsVertices.hasNormal(v, i)
                    ? new Vector3f(ModelsVertices.normal(v, i, 0), ModelsVertices.normal(v, i, 1), ModelsVertices.normal(v, i, 2)) : face;
            buffer.addVertex(pose, ModelsVertices.x(v, i), ModelsVertices.y(v, i), ModelsVertices.z(v, i))
                    .setColor((int) (((argb >> 16) & 0xFF) * r), (int) (((argb >> 8) & 0xFF) * g), (int) ((argb & 0xFF) * b), (argb >>> 24) & 0xFF)
                    .setUv(ModelsVertices.u(v, i), ModelsVertices.v(v, i))
                    .setOverlay(overlay)
                    .setLight(packed)
                    .setNormal(pose, n.x(), n.y(), n.z());
        }
    }
}
