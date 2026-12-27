package dev.universalcraft.client30.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts Forge's RenderLevelStageEvent at AFTER_TRIPWIRE_BLOCKS (1.21.10 only; this mixin's config is not listed for
 * 26.4). The main pass of the frame (the lambda method_62214) draws the chunk layers itself; right after it draws the
 * tripwire layer, as Forge posted the stage. The projection matrix, camera and partial tick are the ones renderLevel
 * was called with for this frame, the render tick the level renderer's tick count, as Forge passed them.
 */
@Mixin(LevelRenderer.class)
abstract class Client30LevelStageMixin {
    @Shadow
    private int ticks;

    @Unique
    private Matrix4f universalcraft$projection;
    @Unique
    private Camera universalcraft$camera;
    @Unique
    private float universalcraft$partialTick;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void universalcraft$frame(GraphicsResourceAllocator allocator, DeltaTracker deltaTracker, boolean outline, Camera camera,
            Matrix4f modelView, Matrix4f projection, Matrix4f cullingProjection, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo ci) {
        universalcraft$projection = projection;
        universalcraft$camera = camera;
        universalcraft$partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
    }

    @Inject(method = "method_62214", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;)V",
            ordinal = 2, shift = At.Shift.AFTER))
    @SuppressWarnings("rawtypes")
    private void universalcraft$afterTripwire(GpuBufferSlice fog, LevelRenderState state, ProfilerFiller profiler, Matrix4f modelView,
            ResourceHandle a, ResourceHandle b, boolean c, Frustum frustum, ResourceHandle d, ResourceHandle e, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS, (LevelRenderer) (Object) this,
                new PoseStack(), universalcraft$projection, ticks, universalcraft$partialTick, universalcraft$camera, frustum));
    }
}
