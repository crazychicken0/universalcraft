package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** RandomPatchConfiguration, removed in 26.1, which mods' own patch features still read. */
public record C27PatchConfig(int tries, int xzSpread, int ySpread, Holder<PlacedFeature> feature) implements W26FeatureConfiguration {
    public static final Codec<C27PatchConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("tries").orElse(128).forGetter(C27PatchConfig::tries),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("xz_spread").orElse(7).forGetter(C27PatchConfig::xzSpread),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("y_spread").orElse(3).forGetter(C27PatchConfig::ySpread),
            PlacedFeature.CODEC.fieldOf("feature").forGetter(C27PatchConfig::feature)
    ).apply(i, C27PatchConfig::new));
}