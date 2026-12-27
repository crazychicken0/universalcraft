package dev.universalcraft.screens33.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.S33Guard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Entity renderers of converted mods cannot close the game (see S33Guard). */
@Mixin(EntityRenderDispatcher.class)
public abstract class S33EntityGuardMixin {
    @WrapMethod(method = "extractEntity")
    private <E extends Entity> EntityRenderState universalcraft$extract(E entity, float partialTick, Operation<EntityRenderState> original) {
        try {
            return original.call(entity, partialTick);
        } catch (Throwable t) {
            EntityRenderer<?, ?> renderer = ((EntityRenderDispatcher) (Object) this).getRenderer(entity);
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
}