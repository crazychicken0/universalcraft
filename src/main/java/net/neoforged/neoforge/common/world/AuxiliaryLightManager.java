package net.neoforged.neoforge.common.world;

import net.minecraft.core.BlockPos;

/** NeoForge's per-chunk store of extra block light, from its signatures. */
public interface AuxiliaryLightManager {
    void setLightAt(BlockPos pos, int light);

    default void removeLightAt(BlockPos pos) {
        setLightAt(pos, 0);
    }

    int getLightAt(BlockPos pos);
}
