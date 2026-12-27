package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;

/**
 * Feature of 26.2 and older (world26), on 26.3 and later. The old Feature was a type: a codec for its configuration
 * and the code that places it, and a ConfiguredFeature paired it with one configuration. Since 26.3 a Feature is the
 * configured thing itself (the old ConfiguredFeature, see {@link W26ConfiguredFeature}) and the game keeps only the
 * type's codec, in the registry FEATURE_TYPE. So this old type is that codec: registering it as a feature type works
 * as it did, and it reads a configured feature written the old way, {"type": ..., "config": {...}}.
 */
public abstract class W26Feature<FC extends W26FeatureConfiguration> extends MapCodec<W26ConfiguredFeature> {
    /** The level an old feature is placing in, for the old BlockStateProvider.getState that was not given it. */
    private static final ThreadLocal<WorldGenLevel> PLACING = new ThreadLocal<>();

    private final MapCodec<W26ConfiguredFeature> configured;

    @SuppressWarnings("unchecked")
    public W26Feature(Codec<FC> configCodec) {
        this.configured = configCodec.fieldOf("config").xmap(c -> new W26ConfiguredFeature(this, c), f -> (FC) f.config());
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return configured.keys(ops);
    }

    @Override
    public <T> DataResult<W26ConfiguredFeature> decode(DynamicOps<T> ops, MapLike<T> input) {
        return configured.decode(ops, input);
    }

    @Override
    public <T> RecordBuilder<T> encode(W26ConfiguredFeature input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return configured.encode(input, ops, prefix);
    }

    /** Feature.configuredCodec(): the codec of this feature with a configuration. */
    public Codec<W26ConfiguredFeature> configuredCodec() {
        return codec();
    }

    public abstract boolean place(W26FeaturePlaceContext<FC> context);

    /** Feature.place(config, level, generator, random, origin), which ConfiguredFeature.place called. */
    public boolean place(FC config, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!level.ensureCanWrite(origin)) return false;
        WorldGenLevel outer = PLACING.get();
        PLACING.set(level);
        try {
            return place(new W26FeaturePlaceContext<>(Optional.empty(), level, generator, random, origin, config));
        } finally {
            PLACING.set(outer);
        }
    }

    /** The level of the old feature being placed on this thread, or null. */
    public static WorldGenLevel placing() {
        return PLACING.get();
    }

    protected void setBlock(LevelWriter level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
    }

    public static Predicate<BlockState> isReplaceable(TagKey<Block> cannotReplace) {
        return state -> !state.is(cannotReplace);
    }

    protected void safeSetBlock(WorldGenLevel level, BlockPos pos, BlockState state, Predicate<BlockState> canReplace) {
        if (canReplace.test(level.getBlockState(pos))) level.setBlock(pos, state, 2);
    }

    public static boolean isStone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    public static boolean isDirt(BlockState state) {
        return state.is(BlockTags.DIRT);
    }

    public static boolean isGrassOrDirt(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, W26Feature::isDirt);
    }

    protected void markAboveForPostProcessing(WorldGenLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos pos = origin.mutable();
        for (int i = 0; i < 2; i++) {
            pos.move(Direction.UP);
            if (level.getBlockState(pos).isAir()) return;
            level.getChunk(pos).markPosForPostProcessing(pos);
        }
    }
}
