package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** tinkers17: 1.20.1 (Forge) members that both targets lack. */
public final class T17Shims {
    private T17Shims() {
    }

    /** Forge's LevelReader.isAreaLoaded(center, range): every chunk of the cube around the centre is loaded. */
    public static boolean isAreaLoaded(ServerLevel level, BlockPos center, int range) {
        return level.hasChunksAt(center.offset(-range, -range, -range), center.offset(range, range, range));
    }
}
