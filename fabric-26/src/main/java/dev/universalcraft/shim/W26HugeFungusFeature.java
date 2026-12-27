package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;

/**
 * HugeFungusFeature of 26.2 and older (world26), which mods extended. 26.3 made it a final record holding its
 * settings; this old type builds that record from the old configuration and lets the game's own code place it, stem
 * and hat included (they are private there, so they are looked up once).
 */
public class W26HugeFungusFeature extends W26Feature<W26HugeFungusConfiguration> {
    private static final MethodHandle STEM, HAT;

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(HugeFungusFeature.class, MethodHandles.lookup());
            MethodType type = MethodType.methodType(void.class, WorldGenLevel.class, RandomSource.class, BlockPos.class, int.class, boolean.class);
            STEM = lookup.findVirtual(HugeFungusFeature.class, "placeStem", type);
            HAT = lookup.findVirtual(HugeFungusFeature.class, "placeHat", type);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public W26HugeFungusFeature(Codec<W26HugeFungusConfiguration> codec) {
        super(codec);
    }

    /** The game's feature with these settings. */
    public static HugeFungusFeature of(W26HugeFungusConfiguration c) {
        return new HugeFungusFeature(c.validBaseState, c.stemState, c.hatState, c.decorState, c.replaceableBlocks, c.planted);
    }

    @Override
    public boolean place(W26FeaturePlaceContext<W26HugeFungusConfiguration> context) {
        return of(context.config()).place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    }

    public void placeStem(WorldGenLevel level, RandomSource random, W26HugeFungusConfiguration config, BlockPos origin, int height, boolean huge) {
        invoke(STEM, of(config), level, random, origin, height, huge);
    }

    public void placeHat(WorldGenLevel level, RandomSource random, W26HugeFungusConfiguration config, BlockPos origin, int height, boolean huge) {
        invoke(HAT, of(config), level, random, origin, height, huge);
    }

    private static void invoke(MethodHandle h, HugeFungusFeature f, WorldGenLevel level, RandomSource random, BlockPos origin, int height, boolean huge) {
        try {
            h.invoke(f, level, random, origin, height, huge);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
