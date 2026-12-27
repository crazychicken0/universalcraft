package dev.universalcraft.models;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.RenderTypeGroup;

import java.util.List;

/**
 * The render types Forge 1.20.1 models name, on 26.4. Forge knew a model's "render_type" by name (its
 * NamedRenderTypeManager); 26.4 draws chunks in three layers and items in a few sheets, so each name maps to the
 * moving-block type of its layer and the item sheet of the block atlas, where Forge's named types drew.
 */
public final class ModelsRenderTypes {
    private ModelsRenderTypes() {}

    public static List<RenderType> chunkTypes() {
        return List.of(RenderTypes.solidMovingBlock(), RenderTypes.cutoutMovingBlock(), RenderTypes.translucentMovingBlock());
    }

    /** Forge's named types; EMPTY for an unknown name, as Forge answered. */
    public static RenderTypeGroup named(Identifier name) {
        if (name == null || !name.getNamespace().equals("minecraft")) return RenderTypeGroup.EMPTY;
        return switch (name.getPath()) {
            case "solid" -> new RenderTypeGroup(RenderTypes.solidMovingBlock(), Sheets.cutoutBlockItemSheet());
            case "cutout", "cutout_mipped", "cutout_mipped_all" -> new RenderTypeGroup(RenderTypes.cutoutMovingBlock(), Sheets.cutoutBlockItemSheet());
            case "translucent", "tripwire" -> new RenderTypeGroup(RenderTypes.translucentMovingBlock(), Sheets.translucentBlockItemSheet());
            default -> RenderTypeGroup.EMPTY;
        };
    }

    /** The chunk layer a block render type stands for, or null to let each quad's texture decide. */
    public static ChunkSectionLayer layer(RenderType type) {
        if (type == null) return null;
        if (type == RenderTypes.solidMovingBlock()) return ChunkSectionLayer.SOLID;
        if (type == RenderTypes.cutoutMovingBlock()) return ChunkSectionLayer.CUTOUT;
        if (type == RenderTypes.translucentMovingBlock()) return ChunkSectionLayer.TRANSLUCENT;
        // Any other type a mod made: what it says of blending is all there is to go by.
        return type.hasBlending() ? ChunkSectionLayer.TRANSLUCENT : null;
    }

    /** Whether an item render type draws translucent quads; null when the texture decides. */
    public static Boolean translucentItem(RenderType type) {
        if (type == null) return null;
        return type.hasBlending();
    }
}
