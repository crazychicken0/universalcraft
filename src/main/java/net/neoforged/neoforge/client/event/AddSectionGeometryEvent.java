package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * NeoForge's event asking mods for extra geometry to bake into a chunk section, from its signatures. Posted by
 * {@code ClientHooks.gatherAdditionalRenderers}, which section builders call (Sodium's NeoForge build does).
 */
public class AddSectionGeometryEvent extends Event {
    private final List<AdditionalSectionRenderer> renderers = new ArrayList<>();
    private final BlockPos origin;
    private final Level level;

    public AddSectionGeometryEvent(BlockPos origin, Level level) {
        this.origin = origin;
        this.level = level;
    }

    public void addRenderer(AdditionalSectionRenderer renderer) {
        renderers.add(renderer);
    }

    public List<AdditionalSectionRenderer> getAdditionalRenderers() {
        return renderers;
    }

    public BlockPos getSectionOrigin() {
        return origin;
    }

    public Level getLevel() {
        return level;
    }

    @FunctionalInterface
    public interface AdditionalSectionRenderer {
        void render(SectionRenderingContext context);
    }

    public static final class SectionRenderingContext {
        private final Function<ChunkSectionLayer, VertexConsumer> buffers;
        private final BlockAndTintGetter region;
        private final PoseStack poseStack;

        public SectionRenderingContext(Function<ChunkSectionLayer, VertexConsumer> buffers, BlockAndTintGetter region, PoseStack poseStack) {
            this.buffers = buffers;
            this.region = region;
            this.poseStack = poseStack;
        }

        public VertexConsumer getOrCreateChunkBuffer(ChunkSectionLayer layer) {
            return buffers.apply(layer);
        }

        public PoseStack getPoseStack() {
            return poseStack;
        }

        public BlockAndTintGetter getRegion() {
            return region;
        }
    }
}
