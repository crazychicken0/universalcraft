package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

/** NoneFeatureConfiguration of 26.2 and older, for old features without settings (see W26FeatureConfiguration). */
public class W26NoneFeatureConfiguration implements W26FeatureConfiguration {
    public static final W26NoneFeatureConfiguration INSTANCE = new W26NoneFeatureConfiguration();
    public static final Codec<W26NoneFeatureConfiguration> CODEC = MapCodec.unit(INSTANCE).codec();
}