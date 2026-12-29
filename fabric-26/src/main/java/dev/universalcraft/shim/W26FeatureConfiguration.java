package dev.universalcraft.shim;

import java.util.stream.Stream;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * FeatureConfiguration of 26.2 and older (world26). Since 26.3 a feature holds its own settings, so the interface is
 * gone; old configurations still implement this one.
 */
public interface W26FeatureConfiguration {
    /** FeatureConfiguration.NONE. */
    W26NoneFeatureConfiguration NONE = new W26NoneFeatureConfiguration();

    /** The configured features this one places, as the old getFeatures() listed them (now Feature.getSubFeatures). */
    default Stream<Feature> getFeatures() {
        return Stream.empty();
    }
}
