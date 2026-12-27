package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ChunkPos;

/** The 26.4 copy of C32Shims. */
public final class C32Shims {
    private C32Shims() { }

    /** 1.20.1 {@code new RecipeManager()}: an empty manager (see the 1.21.10 copy). */
    public static RecipeManager recipeManager() {
        return new RecipeManager(RegistryAccess.EMPTY);
    }

    /** {@code new ChunkPos(BlockPos)}: the chunk holding the position. */
    public static ChunkPos chunkPos(BlockPos pos) {
        return ChunkPos.containing(pos);
    }
}
