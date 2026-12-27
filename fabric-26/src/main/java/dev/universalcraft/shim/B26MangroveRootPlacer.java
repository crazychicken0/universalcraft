package dev.universalcraft.shim;

import com.mojang.datafixers.Products;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacer;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * biomes26: MangroveRootPlacer as mods' subclasses of 1.20.1 had it (rules in biomes26-26.rules). Since 26.1 a root
 * placer places into a WorldGenLevel (the old placers were handed the same level as a LevelSimulatedReader), and since
 * 26.3 it is given the tree feature, which holds what the old TreeConfiguration held (a class rule renames that), and
 * its root provider is a Holder. This class keeps the old constructor, taking the provider itself (as Holder.direct,
 * which is what an inline provider decodes to), and the old placeRoot: the game's calls of the new one reach the old one,
 * which a subclass may override, and the old one, called by such an override as super, does what the game does.
 */
public class B26MangroveRootPlacer extends MangroveRootPlacer {
    public B26MangroveRootPlacer(IntProvider trunkOffsetY, BlockStateProvider rootProvider, Optional<AboveRootPlacement> aboveRootPlacement,
                                 MangroveRootPlacement mangroveRootPlacement) {
        super(trunkOffsetY, Holder.direct(rootProvider), aboveRootPlacement, mangroveRootPlacement);
    }

    @Override
    protected void placeRoot(WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random, BlockPos pos, TreeFeature tree) {
        placeRoot((LevelSimulatedReader) level, setter, random, pos, tree);
    }

    /** The old placeRoot; the level is always the one the game handed the new method. */
    protected void placeRoot(LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> setter, RandomSource random, BlockPos pos, TreeFeature tree) {
        super.placeRoot((WorldGenLevel) level, setter, random, pos, tree);
    }

    /**
     * RootPlacer.rootPlacerParts as of 1.20.1: the same fields, with the root provider as the provider itself rather
     * than a Holder, which is what the old constructors of mods' root placers take. Old data writes the provider inline.
     */
    public static <P extends RootPlacer> Products.P3<RecordCodecBuilder.Mu<P>, IntProvider, BlockStateProvider, Optional<AboveRootPlacement>> oldRootPlacerParts(
            RecordCodecBuilder.Instance<P> instance) {
        Products.P3<RecordCodecBuilder.Mu<P>, IntProvider, Holder<BlockStateProvider>, Optional<AboveRootPlacement>> parts = RootPlacer.rootPlacerParts(instance);
        return new Products.P3<>(parts.t1(), instance.map(Holder::value, parts.t2()), parts.t3());
    }
}
