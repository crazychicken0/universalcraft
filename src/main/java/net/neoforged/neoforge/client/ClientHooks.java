// Parts of this file follow NeoForge (LGPL-2.1-only), Copyright (c) NeoForged and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.neoforged.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The rendering part of NeoForge 21.10's client hooks, from its signatures and behaviour. Other parts belong to other
 * areas of UniversalCraft.
 */
public final class ClientHooks {
    private ClientHooks() {}

    /**
     * Called by NeoForge's EntityRenderersEvent.RegisterLayerDefinitions. Older mods (Quark, Supplementaries through
     * Moonlight) register their entity model layers here; without it every renderer that bakes its layer fails.
     */
    public static void registerLayerDefinition(ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
        dev.universalcraft.shim.ClientLayers.registerModelLayer(layer, supplier);
    }

    /** Asks mods, through AddSectionGeometryEvent on the game bus, what else to bake into the section at origin. */
    public static List<AddSectionGeometryEvent.AdditionalSectionRenderer> gatherAdditionalRenderers(BlockPos origin, Level level) {
        AddSectionGeometryEvent event = new AddSectionGeometryEvent(origin, level);
        NeoForge.EVENT_BUS.post(event);
        return event.getAdditionalRenderers();
    }

    /** Runs the gathered renderers on a section being built. */
    public static void addAdditionalGeometry(List<AddSectionGeometryEvent.AdditionalSectionRenderer> renderers,
                                             Function<ChunkSectionLayer, VertexConsumer> buffers, RenderSectionRegion region, PoseStack pose) {
        if (renderers.isEmpty()) return;
        AddSectionGeometryEvent.SectionRenderingContext context = new AddSectionGeometryEvent.SectionRenderingContext(buffers, region, pose);
        for (AddSectionGeometryEvent.AdditionalSectionRenderer r : renderers) r.render(context);
    }

    /**
     * Pulls the edges of generated item model elements in by the sprite's shrink ratio, which hides the seams between
     * the elements of an item generated from its texture. Each element with a single face not facing along Z is moved
     * toward the centre on X and Y.
     */
    public static List<BlockElement> fixItemModelSeams(List<BlockElement> elements, TextureAtlasSprite sprite) {
        float ratio = -sprite.uvShrinkRatio();
        elements.replaceAll(e -> {
            Map<Direction, ?> faces = e.faces();
            if (faces.size() != 1 || faces.keySet().iterator().next().getAxis() == Direction.Axis.Z) return e;
            Vector3f from = new Vector3f(inward(ratio, e.from().x()), inward(ratio, e.from().y()), e.from().z());
            Vector3f to = new Vector3f(inward(ratio, e.to().x()), inward(ratio, e.to().y()), e.to().z());
            return new BlockElement(from, to, e.faces(), e.rotation(), e.shade(), e.lightEmission());
        });
        return elements;
    }

    private static float inward(float ratio, float v) {
        return Mth.clamp(Mth.lerp(ratio, v, 8.0F), 0.0F, 16.0F);
    }
}
