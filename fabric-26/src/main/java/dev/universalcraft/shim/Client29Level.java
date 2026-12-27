package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The copy for 26.4 (rules in client29-26.rules): world drawing calls of before 1.21.9 and 26.1, and a command
 * suggestion helper. See the 1.21.10 copy.
 */
public final class Client29Level {
    private Client29Level() {}

    /** The level renderer's buffers while UniversalCraft posts a world drawing event, null otherwise. */
    private static Client29CaptureSource drawing;

    /** Sets the buffers of the event being posted (null after it); answers those it replaces. Render thread only. */
    public static Client29CaptureSource drawing(Client29CaptureSource buffers) {
        Client29CaptureSource was = drawing;
        drawing = buffers;
        return was;
    }

    /**
     * RenderBuffers.bufferSource(), the level renderer's buffers that drew at once. 26.4 has none: it is answered only
     * during the events UniversalCraft posts while the world is drawn (RenderHighlightEvent), with the buffers of that
     * event, which hand what is drawn to the frame. Elsewhere nothing would draw what is written, so it throws.
     */
    public static RenderBufferSource bufferSource(RenderBuffers buffers) {
        if (drawing == null) throw new IllegalStateException("RenderBuffers.bufferSource() outside of a world drawing event; 26.4 has no buffers that draw at once");
        return drawing;
    }

    /**
     * RenderType.lines(): the lines the old game drew outlines with, which blended by their alpha. 26.4 draws its block
     * outline, the same black at 40%, with linesTranslucent, its plain lines type being for opaque lines.
     */
    public static RenderType lines() {
        return RenderTypes.linesTranslucent();
    }

    /** RenderType.armorCutoutNoCull(texture), now in RenderTypes. */
    public static RenderType armorCutoutNoCull(Identifier texture) {
        return T40Glint.remember(RenderTypes.armorCutoutNoCull(texture), texture);
    }

    /**
     * RenderType.entityCutoutNoCullZOffset(texture): 26.4 names the culling entity types "...Cull" and dropped "NoCull"
     * from the others (as entityCutoutNoCull became entityCutout), so this is entityCutoutZOffset.
     */
    public static RenderType entityCutoutNoCullZOffset(Identifier texture) {
        return T40Glint.remember(RenderTypes.entityCutoutZOffset(texture), texture);
    }

    /** Sheets.cutoutBlockSheet(): the culling cutout entity type on the block atlas, which Sheets no longer offers. */
    public static RenderType cutoutBlockSheet() {
        return RenderTypes.entityCutoutCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
    }

    /**
     * LevelRenderer.renderHitOutline(poseStack, consumer, entity, camX, camY, camZ, pos, state): every edge of the block's
     * shape for that entity, at the block's place relative to the camera, black at 40% opacity, written as the old
     * ShapeRenderer.renderShape wrote lines (normal along the edge), with 26.4's line width for the window.
     */
    public static void renderHitOutline(LevelRenderer renderer, PoseStack poseStack, VertexConsumer consumer, Entity entity, double camX,
                                        double camY, double camZ, BlockPos pos, BlockState state) {
        float x = (float) (pos.getX() - camX), y = (float) (pos.getY() - camY), z = (float) (pos.getZ() - camZ);
        int color = ARGB.colorFromFloat(0.4F, 0.0F, 0.0F, 0.0F);
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        PoseStack.Pose pose = poseStack.last();
        state.getShape(Minecraft.getInstance().level, pos, CollisionContext.of(entity)).forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
            float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= length;
            dy /= length;
            dz /= length;
            consumer.addVertex(pose, (float) (x1 + x), (float) (y1 + y), (float) (z1 + z)).setColor(color).setNormal(pose, dx, dy, dz).setLineWidth(width);
            consumer.addVertex(pose, (float) (x2 + x), (float) (y2 + y), (float) (z2 + z)).setColor(color).setNormal(pose, dx, dy, dz).setLineWidth(width);
        });
    }

    /** new SheetedDecalTextureGenerator(consumer, cameraPose, normalPose, textureScale): the pose is now given whole. */
    public static SheetedDecalTextureGenerator newDecal(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float textureScale) {
        PoseStack stack = new PoseStack();
        stack.last().pose().set(pose);
        stack.last().normal().set(normal);
        return new SheetedDecalTextureGenerator(consumer, stack.last(), textureScale);
    }

    /**
     * SharedSuggestionProvider.registryAccess(): the old server source answered the server's registries and the
     * client's its connection's. Each source's level holds those same ones (a server level the server's, the client's
     * level the connection's), so they are taken from it, or from the server without a level.
     */
    public static net.minecraft.core.RegistryAccess suggestionRegistries(net.minecraft.commands.suggestions.SuggestionContext context) {
        if (context.level() != null) return context.level().registryAccess();
        if (context.server() != null) return context.server().registryAccess();
        throw new IllegalStateException("registryAccess() of a suggestion source with neither level nor server");
    }

    /** SharedSuggestionProvider.suggestRegistryElements(key, type, builder, context): the same method, its context now first. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestRegistryElements(
            net.minecraft.commands.suggestions.SuggestionContext source, net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<?>> key,
            net.minecraft.commands.suggestions.SuggestionContext.ElementSuggestionType type, com.mojang.brigadier.suggestion.SuggestionsBuilder builder,
            com.mojang.brigadier.context.CommandContext<?> context) {
        return source.suggestRegistryElements(context, (net.minecraft.resources.ResourceKey) key, type, builder);
    }

    /**
     * SuggestionProviders.register(name, provider): the old game kept the provider under a name, so that a client
     * running the same mod could suggest from its own copy of a server command's provider. 26.4 has no such names: the
     * provider is answered as it is, so a client command suggests from it directly, as before, and for a server command
     * the client asks the server, which suggests from the same provider.
     */
    @SuppressWarnings("unchecked")
    public static <S> SuggestionProvider<S> registerSuggestions(Identifier name, SuggestionProvider<?> provider) {
        return (SuggestionProvider<S>) provider;
    }
}
