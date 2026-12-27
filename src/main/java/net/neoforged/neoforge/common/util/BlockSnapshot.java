package net.neoforged.neoforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * NeoForge's record of a block before something replaces it. It keeps the level, position, flags and the replaced
 * state; the replaced block entity's data and restoring are not provided.
 */
public class BlockSnapshot {
    private final ResourceKey<Level> dim;
    private final LevelAccessor level;
    private final BlockPos pos;
    private final int flags;
    private final BlockState state;

    private BlockSnapshot(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        this.dim = dim;
        this.level = level;
        this.pos = pos.immutable();
        this.state = state;
        this.flags = flags;
    }

    public static BlockSnapshot create(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos) {
        return create(dim, level, pos, 3);
    }

    public static BlockSnapshot create(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, int flags) {
        return new BlockSnapshot(dim, level, pos, level.getBlockState(pos), flags);
    }

    /** UniversalCraft's own: a snapshot of a block that has already been replaced. */
    public static BlockSnapshot of(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, BlockState replaced, int flags) {
        return new BlockSnapshot(dim, level, pos, replaced, flags);
    }

    /** The state that was replaced. */
    public BlockState getState() {
        return state;
    }

    public BlockState getCurrentState() {
        return level.getBlockState(pos);
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getFlags() {
        return flags;
    }

    public ResourceKey<Level> getDimension() {
        return dim;
    }

    @Override
    public String toString() {
        return "BlockSnapshot[" + dim + ", " + pos + ", " + state + "]";
    }
}