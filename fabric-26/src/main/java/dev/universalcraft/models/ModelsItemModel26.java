package dev.universalcraft.models;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.render.FabricLayerRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * An item drawn by an old model of a Forge model loader, as Forge's item renderer drew it: the model's overrides pick
 * the model for the stack, its display transform (Forge's applyTransform, which may also pick another model) places
 * it, and each render pass draws its quads in each of its render types.
 */
public final class ModelsItemModel26 implements ItemModel {
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};
    private final Identifier model;
    private final ItemModel fallback;
    private final Matrix4fc transformation;

    ModelsItemModel26(Identifier model, ItemModel fallback, Matrix4fc transformation) {
        this.model = model;
        this.fallback = fallback;
        this.transformation = transformation;
    }

    /** The old model drawn (ClientModels26). */
    Identifier model() {
        return model;
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, ClientLevel level,
                       ItemOwner owner, int seed) {
        ModelsBakedModel legacy = ModelsLegacyModels.baked(model);
        if (legacy == null) {
            fallback.update(state, stack, resolver, context, level, owner, seed);
            return;
        }
        LivingEntity living = owner != null ? owner.asLivingEntity() : null;
        ModelsBakedModel resolved = legacy.getOverrides().resolve(legacy, stack, level, living, seed);
        if (resolved == null) resolved = legacy;
        // Stacks drawn by different models must not share what the game caches of a drawn item.
        state.appendModelIdentityElement(resolved);
        PoseStack pose = new PoseStack();
        ModelsBakedModel drawn = resolved.applyTransform(context, pose, context.leftHand());
        // Forge drew with the display transform and then moved the model's centre to it. The layer's own transform
        // (none, which only centres) comes first here, so that is undone around the old order.
        Matrix4f local = new Matrix4f().translation(0.5F, 0.5F, 0.5F).mul(pose.last().pose()).translate(-0.5F, -0.5F, -0.5F).mul(transformation);
        RandomSource random = RandomSource.create();
        for (ModelsBakedModel pass : drawn.getRenderPasses(stack, true)) {
            for (RenderType type : pass.getRenderTypes(stack, true)) {
                ItemStackRenderState.LayerRenderState layer = state.newLayer();
                layer.setUsesBlockLight(pass.usesBlockLight());
                if (pass.getParticleIcon() != null) layer.setParticleMaterial(new Material.Baked(pass.getParticleIcon(), false));
                layer.setItemTransform(ItemTransform.NO_TRANSFORM);
                layer.setLocalTransform(local);
                if (stack.hasFoil()) layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
                QuadEmitter emitter = ((FabricLayerRenderState) (Object) layer).emitter();
                int maxTint = -1;
                for (Direction side : SIDES) {
                    random.setSeed(42L);
                    for (ModelsBakedQuad q : pass.getQuads(null, side, random, ModelData.EMPTY, type)) {
                        ModelsEmit.emit(emitter, q, null, null, type);
                        maxTint = Math.max(maxTint, q.getTintIndex());
                    }
                }
                // The old item colour of each tint index the quads use, as Forge's item renderer coloured them.
                if (dev.universalcraft.shim.ClientColors.hasItemColor(stack.getItem())) {
                    for (int t = 0; t <= maxTint; t++) layer.tintLayers().add(dev.universalcraft.shim.ClientColors.itemColor(stack, t));
                }
            }
        }
    }
}
