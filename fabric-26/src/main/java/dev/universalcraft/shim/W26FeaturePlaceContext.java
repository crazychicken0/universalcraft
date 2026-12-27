package dev.universalcraft.shim;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * FeaturePlaceContext of 26.2 and older (world26): what an old feature was given to place itself. 26.3 passes the
 * level, generator, random and origin directly, and the configuration is the feature itself.
 */
public class W26FeaturePlaceContext<FC extends W26FeatureConfiguration> {
    private final Optional<Feature> topFeature;
    private final WorldGenLevel level;
    private final ChunkGenerator chunkGenerator;
    private final RandomSource random;
    private final BlockPos origin;
    private final FC config;

    public W26FeaturePlaceContext(Optional<Feature> topFeature, WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random,
                                  BlockPos origin, FC config) {
        this.topFeature = topFeature;
        this.level = level;
        this.chunkGenerator = chunkGenerator;
        this.random = random;
        this.origin = origin;
        this.config = config;
    }

    public Optional<Feature> topFeature() { return topFeature; }
    public WorldGenLevel level() { return level; }
    public FC config() { return config; }
    public RandomSource random() { return random; }
    public BlockPos origin() { return origin; }
    public ChunkGenerator chunkGenerator() { return chunkGenerator; }
}
