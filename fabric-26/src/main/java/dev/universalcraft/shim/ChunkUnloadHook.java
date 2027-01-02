package dev.universalcraft.shim;

/** Forge's and NeoForge's BlockEntity.onChunkUnloaded, which 26.4's BlockEntity is given. */
public interface ChunkUnloadHook {
    void onChunkUnloaded();
}