package dev.universalcraft.render.ext;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;

/**
 * NeoForge's addition to BlockGetter: a chunk's manager of extra block light. Nothing on this Fabric install keeps
 * such light, so there is none to report: null, which NeoForge also answers where a level has no manager.
 */
public interface NeoBlockGetter {
    default AuxiliaryLightManager getAuxLightManager(BlockPos pos) {
        return getAuxLightManager(new ChunkPos(pos));
    }

    default AuxiliaryLightManager getAuxLightManager(ChunkPos pos) {
        return null;
    }
}