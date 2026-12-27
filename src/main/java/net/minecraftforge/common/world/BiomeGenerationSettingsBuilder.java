package net.minecraftforge.common.world;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * screens33: what a mod's own biome modifier type adds to a biome. Only additions are recorded (ForgeBiomes applies
 * them through Fabric's biome API); Forge's methods for reading or removing what the biome has are not here.
 */
public class BiomeGenerationSettingsBuilder extends BiomeGenerationSettings.PlainBuilder {
    private final List<Map.Entry<GenerationStep.Decoration, Holder<PlacedFeature>>> added = new ArrayList<>();

    @Override
    public BiomeGenerationSettings.PlainBuilder addFeature(GenerationStep.Decoration step, Holder<PlacedFeature> feature) {
        added.add(Map.entry(step, feature));
        return this;
    }

    public List<Map.Entry<GenerationStep.Decoration, Holder<PlacedFeature>>> universalcraft$added() {
        return added;
    }
}