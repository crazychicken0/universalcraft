package dev.universalcraft.forge;

import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeModifier;

import java.util.Optional;

/**
 * Forge's biome modifiers applied through Fabric API's biome modification API (1.21.10; fabric-26 has the 26.4 copy).
 * Fabric API changes the biomes once the world's data is loaded, before the server starts; the modifiers read then
 * are those of that load, found through Fabric's dynamic registry setup event.
 */
public final class ForgeBiomesFabric {
    private static volatile Registry<BiomeModifier> loaded;

    private ForgeBiomesFabric() { }

    static void init() {
        DynamicRegistries.register(ForgeBiomes.KEY, BiomeModifier.DIRECT_CODEC);
        DynamicRegistrySetupCallback.EVENT.register(view -> view.<BiomeModifier>getOptional(ForgeBiomes.KEY).ifPresent(r -> loaded = r));
        phase(ModificationPhase.ADDITIONS, BiomeModifier.Phase.ADD, "forge_biome_modifiers_add");
        phase(ModificationPhase.REMOVALS, BiomeModifier.Phase.REMOVE, "forge_biome_modifiers_remove");
    }

    private static void phase(ModificationPhase fabric, BiomeModifier.Phase forge, String name) {
        BiomeModifications.create(ResourceLocation.fromNamespaceAndPath("universalcraft", name)).add(fabric,
                s -> selected(forge, s.getBiomeRegistryEntry()),
                (s, c) -> apply(forge, s.getBiomeRegistryEntry(), c));
    }

    private static boolean selected(BiomeModifier.Phase phase, Holder<Biome> biome) {
        Registry<BiomeModifier> r = loaded;
        if (r == null) return false;
        for (BiomeModifier m : r) if (ForgeBiomes.selects(m, phase, biome)) return true;
        return false;
    }

    private static void apply(BiomeModifier.Phase phase, Holder<Biome> biome, BiomeModificationContext c) {
        Registry<BiomeModifier> r = loaded;
        for (BiomeModifier m : r) {
            if (!ForgeBiomes.selects(m, phase, biome)) continue;
            if (m instanceof ForgeBiomes.AddFeatures a) {
                for (Holder<PlacedFeature> f : a.features()) {
                    Optional<ResourceKey<PlacedFeature>> key = key(f, r, m);
                    if (key.isPresent()) c.getGenerationSettings().addFeature(a.step(), key.get());
                }
            } else if (m instanceof ForgeBiomes.RemoveFeatures rf) {
                for (Holder<PlacedFeature> f : rf.features()) {
                    Optional<ResourceKey<PlacedFeature>> key = key(f, r, m);
                    if (key.isEmpty()) continue;
                    for (GenerationStep.Decoration step : rf.steps()) c.getGenerationSettings().removeFeature(step, key.get());
                }
            } else if (m instanceof ForgeBiomes.AddSpawns s) {
                for (ForgeBiomes.Spawner sp : s.spawners()) {
                    c.getSpawnSettings().addSpawn(sp.type().getCategory(), new MobSpawnSettings.SpawnerData(sp.type(), sp.minCount(), sp.maxCount()), sp.weight());
                }
            } else if (m instanceof ForgeBiomes.RemoveSpawns rs) {
                c.getSpawnSettings().removeSpawns((category, data) -> rs.entityTypes().contains(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(data.type())));
            } else {
                for (var added : ForgeBiomes.modded(m, biome)) {
                    Optional<ResourceKey<PlacedFeature>> key = key(added.getValue(), r, m);
                    if (key.isPresent()) c.getGenerationSettings().addFeature(added.getKey(), key.get());
                }
            }
        }
    }

    /** Fabric adds and removes placed features by key; one written inline in the modifier has none. */
    private static Optional<ResourceKey<PlacedFeature>> key(Holder<PlacedFeature> f, Registry<BiomeModifier> r, BiomeModifier m) {
        Optional<ResourceKey<PlacedFeature>> key = f.unwrapKey();
        if (key.isEmpty()) {
            ForgeBiomes.LOG.error("UniversalCraft: Forge biome modifier {} names a placed feature written inline, which Fabric's biome API cannot add"
                    + " or remove by key; that feature was left out", r.getKey(m));
        }
        return key;
    }
}
