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
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.Optional;

/**
 * tinkers18: 1.20.1's AbstractTreeGrower. Intermediary names: method_11430 getConfiguredFeature, method_11431
 * growTree, method_24282 hasFlowers. 26.4 has its own copy (fabric-26).
 */
public abstract class T18TreeGrower {
    protected abstract ResourceKey<ConfiguredFeature<?, ?>> method_11430(RandomSource random, boolean flowers);

    public boolean method_11431(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state,
                                RandomSource random) {
        ResourceKey<ConfiguredFeature<?, ?>> key = method_11430(random, method_24282(level, pos));
        if (key == null) {
            return false;
        }
        Optional<Holder.Reference<ConfiguredFeature<?, ?>>> feature =
                level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).get(key);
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

    private boolean method_24282(LevelAccessor level, BlockPos pos) {
        for (BlockPos near : BlockPos.MutableBlockPos.betweenClosed(pos.below().north(2).west(2),
                pos.above().south(2).east(2))) {
            if (level.getBlockState(near).is(BlockTags.FLOWERS)) {
                return true;
            }
        }
        return false;
    }
}
