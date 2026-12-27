package dev.universalcraft.render.ext;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.state.BlockState;

/** NeoForge 21.10's addition to BlockModelPart: the layer the part is drawn in, by default the block's own. */
public interface NeoBlockModelPart {
    default ChunkSectionLayer getRenderType(BlockState state) {
        return ItemBlockRenderTypes.getChunkRenderType(state);
    }
}