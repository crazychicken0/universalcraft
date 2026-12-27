package dev.universalcraft.forge;

import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeModifier;

import java.util.Optional;

/**
 * Forge's biome modifiers applied through Fabric API's biome modification API, as in the 1.21.10 copy of this class.
 * On 26.4 the selection context gives the loaded registries itself, and a spawner's group size is an int provider: the
 * old min and max counts, uniform between them as the game drew them.
 */
public final class ForgeBiomesFabric {
    private ForgeBiomesFabric() { }

    static void init() {
        DynamicRegistries.register(ForgeBiomes.KEY, BiomeModifier.DIRECT_CODEC);
        phase(ModificationPhase.ADDITIONS, BiomeModifier.Phase.ADD, "forge_biome_modifiers_add");
        phase(ModificationPhase.REMOVALS, BiomeModifier.Phase.REMOVE, "forge_biome_modifiers_remove");
    }

    private static void phase(ModificationPhase fabric, BiomeModifier.Phase forge, String name) {
        BiomeModifications.create(Identifier.fromNamespaceAndPath("universalcraft", name)).add(fabric,
                s -> selected(forge, s),
                (s, c) -> apply(forge, s, c));
    }

    private static Registry<BiomeModifier> loaded(BiomeSelectionContext s) {
        return s.getRegistryAccess().lookup(ForgeBiomes.KEY).orElse(null);
    }

    private static boolean selected(BiomeModifier.Phase phase, BiomeSelectionContext s) {
        Registry<BiomeModifier> r = loaded(s);
        if (r == null) return false;
        for (BiomeModifier m : r) if (ForgeBiomes.selects(m, phase, s.getBiomeHolder())) return true;
        return false;
    }

    private static void apply(BiomeModifier.Phase phase, BiomeSelectionContext s, BiomeModificationContext c) {
        Registry<BiomeModifier> r = loaded(s);
        Holder<Biome> biome = s.getBiomeHolder();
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
            } else if (m instanceof ForgeBiomes.AddSpawns sp) {
                for (ForgeBiomes.Spawner one : sp.spawners()) {
                    c.getMobSpawnSettings().addSpawn(one.type().getCategory(),
                            new MobSpawnSettings.SpawnerData(one.type(), UniformInt.of(one.minCount(), one.maxCount())), one.weight());
                }
            } else if (m instanceof ForgeBiomes.RemoveSpawns rs) {
                c.getMobSpawnSettings().removeSpawns((category, data) -> rs.entityTypes().contains(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(data.type())));
            } else {
                for (var added : ForgeBiomes.modded(m, biome)) {
                    Optional<ResourceKey<PlacedFeature>> key = key(added.getValue(), r, m);
                    if (key.isPresent()) c.getGenerationSettings().addFeature(added.getKey(), key.get());
                }
            }
        }
    }

    private static Optional<ResourceKey<PlacedFeature>> key(Holder<PlacedFeature> f, Registry<BiomeModifier> r, BiomeModifier m) {
        Optional<ResourceKey<PlacedFeature>> key = f.unwrapKey();
        if (key.isEmpty()) {
            ForgeBiomes.LOG.error("UniversalCraft: Forge biome modifier {} names a placed feature written inline, which Fabric's biome API cannot add"
                    + " or remove by key; that feature was left out", r.getKey(m));
        }
        return key;
    }
}
