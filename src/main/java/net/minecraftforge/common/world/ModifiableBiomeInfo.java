package net.minecraftforge.common.world;

/** screens33: the part of Forge's ModifiableBiomeInfo a mod's biome modifier writes to (its generation settings). */
public class ModifiableBiomeInfo {
    public static class BiomeInfo {
        public static class Builder {
            private final BiomeGenerationSettingsBuilder generation = new BiomeGenerationSettingsBuilder();

            public BiomeGenerationSettingsBuilder getGenerationSettings() {
                return generation;
            }
        }
    }
}