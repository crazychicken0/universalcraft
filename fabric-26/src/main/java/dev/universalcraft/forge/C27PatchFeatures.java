package dev.universalcraft.forge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * The feature types random_patch, flower and no_bonemeal_flower, removed in 26.1, which the data of older mods still
 * names: each tries the given placed feature at random places around the origin, as it did before.
 */
public final class C27PatchFeatures implements ModInitializer {
    @Override
    public void onInitialize() {
        for (String name : new String[] {"random_patch", "flower", "no_bonemeal_flower"}) {
            Identifier id = Identifier.fromNamespaceAndPath("minecraft", name);
            if (!BuiltInRegistries.FEATURE_TYPE.containsKey(id)) Registry.register(BuiltInRegistries.FEATURE_TYPE, id, type());
        }
    }

    private record Patch(MapCodec<Patch> codec, int tries, int xzSpread, int ySpread, Holder<PlacedFeature> feature) implements Feature {
        @Override
        public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            boolean any = false;
            int xz = xzSpread + 1, y = ySpread + 1;
            for (int i = 0; i < tries; i++) {
                pos.setWithOffset(origin, random.nextInt(xz) - random.nextInt(xz), random.nextInt(y) - random.nextInt(y),
                        random.nextInt(xz) - random.nextInt(xz));
                any |= feature.value().place(level, generator, random, pos);
            }
            return any;
        }
    }

    private static MapCodec<Patch> type() {
        @SuppressWarnings("unchecked")
        MapCodec<Patch>[] self = new MapCodec[1];
        self[0] = RecordCodecBuilder.mapCodec(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("tries").orElse(128).forGetter(Patch::tries),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("xz_spread").orElse(7).forGetter(Patch::xzSpread),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("y_spread").orElse(3).forGetter(Patch::ySpread),
                PlacedFeature.CODEC.fieldOf("feature").forGetter(Patch::feature)
        ).apply(i, (tries, xz, y, feature) -> new Patch(self[0], tries, xz, y, feature)));
        return self[0];
    }
}