package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ChunkPos;

/** Small translations for client32.rules (fabric-26 has its own copy). */
public final class C32Shims {
    private C32Shims() { }

    /**
     * 1.20.1 {@code new RecipeManager()}: an empty manager until a reload fills it. It takes the registries to read
     * recipes with now; an empty one fits, as an unloaded manager reads nothing (its recipe map starts empty).
     */
    public static RecipeManager recipeManager() {
        return new RecipeManager(RegistryAccess.EMPTY);
    }

    /** {@code new ChunkPos(BlockPos)}: the chunk holding the position (26.4: ChunkPos.containing). */
    public static ChunkPos chunkPos(BlockPos pos) {
        return new ChunkPos(pos);
    }
}
