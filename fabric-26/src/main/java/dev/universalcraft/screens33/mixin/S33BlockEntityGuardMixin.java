package dev.universalcraft.screens33.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.S33Guard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block entity renderers of converted mods cannot close the game (see S33Guard). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class S33BlockEntityGuardMixin {
    @WrapMethod(method = "tryExtractRenderState")
    private <E extends BlockEntity, S extends BlockEntityRenderState> S universalcraft$extract(E blockEntity, float partialTick,
            ModelFeatureRenderer.CrumblingOverlay crumbling, boolean flag, Operation<S> original) {
        try {
            return original.call(blockEntity, partialTick, crumbling, flag);
        } catch (Throwable t) {
            BlockEntityRenderer<?, ?> renderer = ((BlockEntityRenderDispatcher) (Object) this).getRenderer(blockEntity);
            if (!S33Guard.converted(renderer)) throw t;
            S33Guard.failed("block entity renderer", renderer, t);
            return null;
        }
    }

    @WrapMethod(method = "submit")
    private <S extends BlockEntityRenderState> void universalcraft$submit(S state, PoseStack pose, SubmitNodeCollector collector,
            CameraRenderState camera, Operation<Void> original) {
        BlockEntityRenderer<?, ?> renderer = ((BlockEntityRenderDispatcher) (Object) this).getRenderer(state);
        if (!S33Guard.converted(renderer)) {
            original.call(state, pose, collector, camera);
            return;
        }
        try {
            original.call(state, S33Guard.copy(pose), collector, camera);
        } catch (Throwable t) {
            S33Guard.failed("block entity renderer", renderer, t);
        }
    }

    // The game catches a renderer's exception itself, inside the methods above, and writes a crash report about it, which
    // asks Windows about the hardware: a tenth of a second, every frame. So it is caught before the game sees it.
    @WrapOperation(method = "submit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;submit(Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void universalcraft$quietSubmit(BlockEntityRenderer<?, ?> renderer, BlockEntityRenderState state, PoseStack pose,
            SubmitNodeCollector collector, CameraRenderState camera, Operation<Void> original) {
        try {
            original.call(renderer, state, pose, collector, camera);
        } catch (Throwable t) {
            if (!S33Guard.converted(renderer)) throw t;
            S33Guard.failed("block entity renderer", renderer, t);
        }
    }
}
