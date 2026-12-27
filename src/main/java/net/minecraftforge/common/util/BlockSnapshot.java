package net.minecraftforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's record of a block before something replaces it, as block place events carry it (tinkers8). It keeps the
 * level, position, flags and the replaced state; the replaced block entity's data (getTag) and restoring are not
 * provided.
 */
public class BlockSnapshot {
    private final ResourceKey<Level> dim;
    private final LevelAccessor level;
    private final BlockPos pos;
    private final int flag;
    private final BlockState block;

    private BlockSnapshot(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, BlockState state, int flag) {
        this.dim = dim;
        this.level = level;
        this.pos = pos.immutable();
        this.block = state;
        this.flag = flag;
    }

    public static BlockSnapshot create(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos) {
        return create(dim, level, pos, 3);
    }

    public static BlockSnapshot create(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, int flag) {
        return new BlockSnapshot(dim, level, pos, level.getBlockState(pos), flag);
    }

    /** UniversalCraft's own: a snapshot of a block that has already been replaced. */
    public static BlockSnapshot of(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos, BlockState replaced, int flag) {
        return new BlockSnapshot(dim, level, pos, replaced, flag);
    }

    public BlockState getCurrentBlock() {
        return level.getBlockState(pos);
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public BlockState getReplacedBlock() {
        return block;
    }

    @Nullable
    public BlockEntity getBlockEntity() {
        return level.getBlockEntity(pos);
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getFlag() {
        return flag;
    }

    public ResourceKey<Level> getDimension() {
        return dim;
    }

    @Override
    public String toString() {
        return "BlockSnapshot[" + dim + ", " + pos + ", " + block + "]";
    }
}