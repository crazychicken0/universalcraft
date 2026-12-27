package dev.universalcraft.shim;

import com.google.common.collect.ImmutableMap;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraftforge.client.event.EntityRenderersEvent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The copy for 26.4, where MultiBufferSource is {@link RenderBuffers} and ItemInHandRenderer became
 * FirstPersonHandsAndItemsRenderer, which no longer draws items for others: renderItem does what the 1.21.10 game's
 * ItemInHandRenderer.renderItem did, through the item model resolver. See the 1.21.10 copy.
 */
public final class Client30Skulls {
    private Client30Skulls() {
    }

    private static final Map<EntityModelSet, Map<SkullBlock.Type, SkullModelBase>> MOD_MODELS = new WeakHashMap<>();

    public static Map<SkullBlock.Type, SkullModelBase> modModels(EntityModelSet models) {
        synchronized (MOD_MODELS) {
            Map<SkullBlock.Type, SkullModelBase> known = MOD_MODELS.get(models);
            if (known != null) return known;
        }
        ImmutableMap.Builder<SkullBlock.Type, SkullModelBase> builder = ImmutableMap.builder();
        ForgeMods.post(mod -> new EntityRenderersEvent.CreateSkullModels(builder, models));
        Map<SkullBlock.Type, SkullModelBase> made = builder.build();
        synchronized (MOD_MODELS) {
            return MOD_MODELS.computeIfAbsent(models, m -> made);
        }
    }

    public static SkullModelBase modModel(EntityModelSet models, SkullBlock.Type type) {
        return modModels(models).get(type);
    }

    public static SkullModelBase.State state(float mouthAnimation, float yRot, float xRot) {
        SkullModelBase.State state = new SkullModelBase.State();
        state.animationPos = mouthAnimation;
        state.yRot = yRot;
        state.xRot = xRot;
        return state;
    }

    /** SkullModelBase.setupAnim(mouthAnimation, yRot, xRot) */
    public static void setupAnim(SkullModelBase model, float mouthAnimation, float yRot, float xRot) {
        model.setupAnim(state(mouthAnimation, yRot, xRot));
    }

    /** ModelPart.render(poseStack, buffer, light, overlay, r, g, b, a) */
    public static void renderPart(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        part.render(poseStack, buffer, light, overlay, ARGB.colorFromFloat(a, r, g, b));
    }

    /** SkullBlockRenderer.createSkullRenderers(models) */
    public static Map<SkullBlock.Type, SkullModelBase> createSkullRenderers(EntityModelSet models) {
        Map<SkullBlock.Type, SkullModelBase> all = new LinkedHashMap<>();
        for (SkullBlock.Types type : SkullBlock.Types.values()) {
            SkullModelBase model = SkullBlockRenderer.createModel(models, type);
            if (model != null) all.put(type, model);
        }
        modModels(models).forEach((type, model) -> {
            if (all.putIfAbsent(type, model) != null) throw new IllegalArgumentException("Multiple entries with same key: " + type);
        });
        return Collections.unmodifiableMap(all);
    }

    /** SkullBlockRenderer.getRenderType(type, profile) */
    public static RenderType getRenderType(SkullBlock.Type type, GameProfile profile) {
        if (type == SkullBlock.Types.PLAYER && profile != null) {
            return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(ResolvableProfile.createResolved(profile)).renderType();
        }
        return SkullBlockRenderer.getSkullRenderType(type, null);
    }

    /** SkullBlockRenderer.renderSkull(direction, yRot, mouthAnimation, poseStack, buffers, light, model, renderType) of 1.20.1 */
    public static void renderSkull(Direction direction, float yRot, float mouthAnimation, PoseStack poseStack, RenderBuffers buffers,
            int light, SkullModelBase model, RenderType renderType) {
        poseStack.pushPose();
        if (direction == null) {
            poseStack.translate(0.5F, 0.0F, 0.5F);
        } else {
            poseStack.translate(0.5F - direction.getStepX() * 0.25F, 0.25F, 0.5F - direction.getStepZ() * 0.25F);
        }
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        VertexConsumer buffer = buffers.getBuffer(renderType);
        setupAnim(model, mouthAnimation, yRot, 0.0F);
        model.renderToBuffer(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
    }

    /**
     * EntityRenderDispatcher.getItemInHandRenderer(), gone in 26.1: the game made one such renderer and gave it to the
     * dispatcher; it is the game renderer's.
     */
    public static FirstPersonHandsAndItemsRenderer itemInHandRenderer(net.minecraft.client.renderer.entity.EntityRenderDispatcher dispatcher) {
        return Minecraft.getInstance().gameRenderer.firstPersonHandsAndItemsRenderer;
    }

    /**
     * ItemInHandRenderer.renderItem(entity, stack, context, leftHand, poseStack, buffers, light): as the 1.21.10 game
     * did it, the item's state resolved for the entity (seeded with its id plus the context's ordinal) and submitted to
     * the collector of the frame the old renderer is drawing into, with no overlay and no outline.
     */
    public static void renderItem(FirstPersonHandsAndItemsRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context,
            boolean leftHand, PoseStack poseStack, RenderBuffers buffers, int light) {
        if (leftHand != context.leftHand()) {
            throw new UnsupportedOperationException("renderItem with leftHand " + leftHand + " for display context " + context);
        }
        if (!(buffers instanceof RenderCapture capture)) {
            throw new IllegalStateException("renderItem of an old renderer outside of drawing an entity or block entity");
        }
        if (stack.isEmpty()) return;
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, entity.level(), entity, entity.getId() + context.ordinal());
        state.submit(poseStack, capture.collector(), light, OverlayTexture.NO_OVERLAY, 0);
    }
}
