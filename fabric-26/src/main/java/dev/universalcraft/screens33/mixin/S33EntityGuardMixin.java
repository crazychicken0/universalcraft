package dev.universalcraft.screens33.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.S33Guard;
import dev.universalcraft.shim.S33Renderers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Entity renderers of converted mods cannot close the game (see S33Guard). */
@Mixin(EntityRenderDispatcher.class)
public abstract class S33EntityGuardMixin {
    @WrapMethod(method = "shouldRender")
    private <E extends Entity> boolean universalcraft$shouldRender(E entity, Frustum frustum, double x, double y, double z,
            float partialTick, Operation<Boolean> original) {
        EntityRenderer<?, ?> renderer = ((EntityRenderDispatcher) (Object) this).getRenderer(entity);
        if (renderer == null) {
            S33Renderers.missingEntity(entity.getType());
            return false;
        }
        return original.call(entity, frustum, x, y, z, partialTick);
    }

    @WrapMethod(method = "extractEntity")
    private <E extends Entity> EntityRenderState universalcraft$extract(E entity, float partialTick, Operation<EntityRenderState> original) {
        EntityRenderer<?, ?> renderer = ((EntityRenderDispatcher) (Object) this).getRenderer(entity);
        if (renderer == null) {
            S33Renderers.missingEntity(entity.getType());
            S33Guard.Skipped skipped = new S33Guard.Skipped();
            skipped.entityType = entity.getType();
            return skipped;
        }
        try {
            return original.call(entity, partialTick);
        } catch (Throwable t) {
            if (!S33Guard.converted(renderer)) throw t;
            S33Guard.failed("entity renderer", renderer, t);
            S33Guard.Skipped skipped = new S33Guard.Skipped();
            skipped.entityType = entity.getType();
            return skipped;
        }
    }

    @WrapMethod(method = "submit")
    private <S extends EntityRenderState> void universalcraft$submit(S state, CameraRenderState camera, double x, double y, double z,
            PoseStack pose, SubmitNodeCollector collector, Operation<Void> original) {
        if (state instanceof S33Guard.Skipped) return;
        EntityRenderer<?, ?> renderer = ((EntityRenderDispatcher) (Object) this).getRenderer(state);
        if (!S33Guard.converted(renderer)) {
            original.call(state, camera, x, y, z, pose, collector);
            return;
        }
        try {
            original.call(state, camera, x, y, z, S33Guard.copy(pose), collector);
        } catch (Throwable t) {
            S33Guard.failed("entity renderer", renderer, t);
        }
    }

    // Caught before the game's own handler, which writes a costly crash report every frame (see the block entity guard).
    @WrapOperation(method = "submit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void universalcraft$quietSubmit(EntityRenderer<?, ?> renderer, EntityRenderState state, PoseStack pose,
            SubmitNodeCollector collector, CameraRenderState camera, Operation<Void> original) {
        try {
            original.call(renderer, state, pose, collector, camera);
        } catch (Throwable t) {
            if (!S33Guard.converted(renderer)) throw t;
            S33Guard.failed("entity renderer", renderer, t);
        }
    }
}
