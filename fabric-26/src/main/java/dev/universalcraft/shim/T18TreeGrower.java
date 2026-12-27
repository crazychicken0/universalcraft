package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.Optional;

/**
 * tinkers18: 1.20.1's AbstractTreeGrower for 26.4, where configured features are the feature registry itself: the
 * mod's key is looked up there by its name.
 */
public abstract class T18TreeGrower {
    protected abstract ResourceKey<?> getConfiguredFeature(RandomSource random, boolean flowers);

    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state,
                            RandomSource random) {
        ResourceKey<?> key = getConfiguredFeature(random, hasFlowers(level, pos));
        if (key == null) {
            return false;
        }
        Optional<? extends Holder<Feature>> feature = level.registryAccess().lookupOrThrow(Registries.FEATURE)
                .get(ResourceKey.create(Registries.FEATURE, key.identifier()));
        if (feature.isEmpty()) {
            return false;
        }
        BlockState fluid = level.getFluidState(pos).createLegacyBlock();
        level.setBlock(pos, fluid, 4);
        if (feature.get().value().place(level, generator, random, pos)) {
            if (level.getBlockState(pos) == fluid) {
                level.sendBlockUpdated(pos, state, fluid, 2);
            }
            return true;
        }
        level.setBlock(pos, state, 4);
        return false;
    }

    private boolean hasFlowers(LevelAccessor level, BlockPos pos) {
        for (BlockPos near : BlockPos.MutableBlockPos.betweenClosed(pos.below().north(2).west(2),
                pos.above().south(2).east(2))) {
            if (level.getBlockState(near).is(BlockTags.FLOWERS)) {
                return true;
            }
        }
        return false;
    }
}
