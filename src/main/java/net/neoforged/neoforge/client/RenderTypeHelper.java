// Parts of this file follow NeoForge (LGPL-2.1-only), Copyright (c) NeoForged and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.neoforged.neoforge.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

/** NeoForge 21.10's choice of render type for drawing a block layer outside the world, from its signatures and behaviour. */
public final class RenderTypeHelper {
    private RenderTypeHelper() {}

    /** For a block drawn like an entity: translucent layers use the translucent item sheet, all others the cutout block sheet. */
    public static RenderType getEntityRenderType(ChunkSectionLayer layer) {
        return layer == ChunkSectionLayer.TRANSLUCENT ? Sheets.translucentItemSheet() : Sheets.cutoutBlockSheet();
    }

    /** For a moving block, such as one a piston pushes. */
    public static RenderType getMovingBlockRenderType(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> RenderType.solid();
            case CUTOUT_MIPPED -> RenderType.cutoutMipped();
            case CUTOUT -> RenderType.cutout();
            case TRANSLUCENT -> RenderType.translucentMovingBlock();
            case TRIPWIRE -> RenderType.tripwire();
        };
    }
}
