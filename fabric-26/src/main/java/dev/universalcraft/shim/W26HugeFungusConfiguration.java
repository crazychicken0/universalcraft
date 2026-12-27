package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;

/**
 * HugeFungusConfiguration of 26.2 and older (world26). Since 26.3 these settings are the HugeFungusFeature record
 * itself; mods extended this class, so it stays a class, with the old public fields and codec.
 */
public class W26HugeFungusConfiguration implements W26FeatureConfiguration {
    public static final Codec<W26HugeFungusConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("valid_base_block").forGetter(c -> c.validBaseState),
            BlockState.CODEC.fieldOf("stem_state").forGetter(c -> c.stemState),
            BlockState.CODEC.fieldOf("hat_state").forGetter(c -> c.hatState),
            BlockState.CODEC.fieldOf("decor_state").forGetter(c -> c.decorState),
            BlockPredicate.CODEC.fieldOf("replaceable_blocks").forGetter(c -> c.replaceableBlocks),
            Codec.BOOL.fieldOf("planted").orElse(false).forGetter(c -> c.planted)
    ).apply(i, W26HugeFungusConfiguration::new));

    public final BlockState validBaseState;
    public final BlockState stemState;
    public final BlockState hatState;
    public final BlockState decorState;
    public final BlockPredicate replaceableBlocks;
    public final boolean planted;

    public W26HugeFungusConfiguration(BlockState validBaseState, BlockState stemState, BlockState hatState, BlockState decorState,
                                      BlockPredicate replaceableBlocks, boolean planted) {
        this.validBaseState = validBaseState;
        this.stemState = stemState;
        this.hatState = hatState;
        this.decorState = decorState;
        this.replaceableBlocks = replaceableBlocks;
        this.planted = planted;
    }
}
