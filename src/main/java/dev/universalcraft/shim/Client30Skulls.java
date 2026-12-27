package dev.universalcraft.shim;

import com.google.common.collect.ImmutableMap;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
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
 * Skulls, skull models and items on heads as Forge 1.20.1 mods drew them (area client30, rules in client30.rules).
 *
 * <p>Forge posted EntityRenderersEvent.CreateSkullModels each time the game made its skull models from a model set
 * (SkullBlockRenderer.createSkullRenderers), so that mods could add models for their own skull types. The game now
 * makes each type's model on its own (SkullBlockRenderer.createModel), and has none for other types; Client30SkullModelsMixin
 * asks {@link #modModel} then, which posts the event once for each model set, as the old game did once per set of skull
 * renderers it made, and keeps what the mods registered with that set.
 */
public final class Client30Skulls {
    private Client30Skulls() {
    }

    private static final Map<EntityModelSet, Map<SkullBlock.Type, SkullModelBase>> MOD_MODELS = new WeakHashMap<>();

    /** The models mods registered for a model set, posting CreateSkullModels the first time the set is asked about. */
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

    /** The model a mod registered for a skull type the game has none for, or null. */
    public static SkullModelBase modModel(EntityModelSet models, SkullBlock.Type type) {
        return modModels(models).get(type);
    }

    /** A skull model's state holding the old setupAnim's three values. */
    public static SkullModelBase.State state(float mouthAnimation, float yRot, float xRot) {
        SkullModelBase.State state = new SkullModelBase.State();
        state.animationPos = mouthAnimation;
        state.yRot = yRot;
        state.xRot = xRot;
        return state;
    }

    /** SkullModelBase.setupAnim(mouthAnimation, yRot, xRot): the same values in a state. */
    public static void setupAnim(SkullModelBase model, float mouthAnimation, float yRot, float xRot) {
        model.setupAnim(state(mouthAnimation, yRot, xRot));
    }

    /** ModelPart.render(poseStack, buffer, light, overlay, r, g, b, a): the colour is one packed int since 1.21. */
    public static void renderPart(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        part.render(poseStack, buffer, light, overlay, ARGB.colorFromFloat(a, r, g, b));
    }

    /**
     * SkullBlockRenderer.createSkullRenderers(models): the game's model for each of its skull types, then what mods
     * register through CreateSkullModels, as Forge built the map.
     */
    public static Map<SkullBlock.Type, SkullModelBase> createSkullRenderers(EntityModelSet models) {
        Map<SkullBlock.Type, SkullModelBase> all = new LinkedHashMap<>();
        for (SkullBlock.Types type : SkullBlock.Types.values()) {
            SkullModelBase model = SkullBlockRenderer.createModel(models, type);
            if (model != null) all.put(type, model);
        }
        modModels(models).forEach((type, model) -> {
            // Forge put both into one ImmutableMap builder, which refuses a type twice.
            if (all.putIfAbsent(type, model) != null) throw new IllegalArgumentException("Multiple entries with same key: " + type);
        });
        return Collections.unmodifiableMap(all);
    }

    /**
     * SkullBlockRenderer.getRenderType(type, profile): a player's head with a profile is drawn with that player's
     * skin, through the game's skin cache (which answers with the default skin until the player's has loaded, as the
     * old skin manager did); every other skull with its type's texture, as before.
     */
    public static RenderType getRenderType(SkullBlock.Type type, GameProfile profile) {
        if (type == SkullBlock.Types.PLAYER && profile != null) {
            return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(ResolvableProfile.createResolved(profile)).renderType();
        }
        return SkullBlockRenderer.getSkullRenderType(type, null);
    }

    /**
     * SkullBlockRenderer.renderSkull(direction, yRot, mouthAnimation, poseStack, buffers, light, model, renderType) as it
     * was in 1.20.1: placed against the wall it hangs on (or in the middle of the block), flipped, posed and drawn
     * white with no overlay.
     */
    public static void renderSkull(Direction direction, float yRot, float mouthAnimation, PoseStack poseStack, MultiBufferSource buffers,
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
     * ItemInHandRenderer.renderItem(entity, stack, context, leftHand, poseStack, buffers, light): the game's, submitted
     * to the collector of the frame the old renderer is drawing into. The left hand flag only flipped the model's
     * display transform, which the display context now says itself; a flag that disagrees with it cannot be drawn.
     */
    public static void renderItem(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context,
            boolean leftHand, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (leftHand != context.leftHand()) {
            throw new UnsupportedOperationException("renderItem with leftHand " + leftHand + " for display context " + context);
        }
        if (!(buffers instanceof RenderCapture capture)) {
            throw new IllegalStateException("renderItem of an old renderer outside of drawing an entity or block entity");
        }
        renderer.renderItem(entity, stack, context, poseStack, capture.collector(), light);
    }
}

