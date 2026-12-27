package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * An old feature type with its configuration (world26): the old ConfiguredFeature, which 26.3's Feature replaces.
 * Its codec is the old type itself, which the type registry holds.
 */
public record W26ConfiguredFeature(W26Feature<?> feature, W26FeatureConfiguration config) implements Feature {
    @Override
    public MapCodec<? extends Feature> codec() {
        return feature;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return ((W26Feature) feature).place(config, level, generator, random, origin);
    }

    @Override
    public Stream<Holder<Feature>> getSubFeatures() {
        return config.getFeatures().map(Holder::direct);
    }
}
