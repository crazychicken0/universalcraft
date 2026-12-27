package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers18: a sapling grown by a 1.20.1 AbstractTreeGrower. 26.4 has its own copy (fabric-26). */
public class T18SaplingBlock extends SaplingBlock {
    private final T18TreeGrower oldGrower;

    public T18SaplingBlock(T18TreeGrower grower, Properties properties) {
        // The game's grower is only its placeholder: every use of it below is replaced.
        super(TreeGrower.OAK, properties);
        this.oldGrower = grower;
    }

    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.cycle(STAGE), 4);
        } else {
            oldGrower.method_11431(level, level.getChunkSource().getGenerator(), pos, state, random);
        }
    }
}
