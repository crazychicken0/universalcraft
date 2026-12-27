package dev.universalcraft.forge;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Forge's biome modifiers (biomes26). The data registry forge:biome_modifier (files under
 * data/&lt;ns&gt;/forge/biome_modifier/, the folder the game uses for a registry of that name) is registered through Fabric
 * API's dynamic registries, so the game reads it with the world's other data; its entries are applied to the biomes
 * through Fabric API's biome modification API (ForgeBiomesFabric, one copy per target), in Forge's phases: additions
 * while Fabric adds, removals while Fabric removes, each phase's modifiers in registry order as Forge ran them.
 *
 * <p>Forge's own types, read as Forge 1.20.1 read them:
 * <ul>
 * <li>forge:none: nothing (a data pack's way to switch a mod's modifier off).</li>
 * <li>forge:add_features {biomes, features, step}: the placed features appended to that step.</li>
 * <li>forge:remove_features {biomes, features, steps (one or a list, default all)}: removed from those steps.</li>
 * <li>forge:add_spawns {biomes, spawners (one or a list of {type, weight, minCount, maxCount})}: each spawner added to
 * the category of its entity type.</li>
 * <li>forge:remove_spawns {biomes, entity_types}: every spawner of those types removed, in all categories.</li>
 * </ul>
 * "biomes" takes the game's forms (an id, a list of ids, a "#tag") and Forge's holder set types forge:any,
 * forge:and {values}, forge:or {values} and forge:not {value}, nested freely.
 */
public final class ForgeBiomes {
    static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    public static final ResourceKey<Registry<BiomeModifier>> KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "biome_modifier"));
    public static final ResourceKey<Registry<Codec<? extends BiomeModifier>>> SERIALIZERS_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "biome_modifier_serializers"));

    private static MappedRegistry<Codec<? extends BiomeModifier>> serializers;

    private ForgeBiomes() { }

    /** Which biomes a modifier applies to. */
    public interface Biomes {
        boolean contains(Holder<Biome> biome);
    }

    /** The game's own holder set: an id, a list of ids or a tag. */
    public record Of(HolderSet<Biome> set) implements Biomes {
        @Override
        public boolean contains(Holder<Biome> biome) {
            return set.contains(biome);
        }
    }

    /** forge:any. */
    public record Any() implements Biomes {
        @Override
        public boolean contains(Holder<Biome> biome) {
            return true;
        }
    }

    /** forge:and: in every one of the sets. */
    public record And(List<Biomes> values) implements Biomes {
        @Override
        public boolean contains(Holder<Biome> biome) {
            for (Biomes b : values) if (!b.contains(biome)) return false;
            return true;
        }
    }

    /** forge:or: in any of the sets. */
    public record Or(List<Biomes> values) implements Biomes {
        @Override
        public boolean contains(Holder<Biome> biome) {
            for (Biomes b : values) if (b.contains(biome)) return true;
            return false;
        }
    }

    /** forge:not: not in the set. */
    public record Not(Biomes value) implements Biomes {
        @Override
        public boolean contains(Holder<Biome> biome) {
            return !value.contains(biome);
        }
    }

    /** "biomes" as Forge read it: an object with a "type" is one of Forge's holder set types, anything else the game's. */
    public static final Codec<Biomes> BIOMES = new Codec<>() {
        private final Codec<HolderSet<Biome>> plain = Biome.LIST_CODEC;

        @Override
        public <T> DataResult<Pair<Biomes, T>> decode(DynamicOps<T> ops, T input) {
            MapLike<T> map = ops.getMap(input).result().orElse(null);
            T typeValue = map == null ? null : map.get("type");
            if (typeValue == null) return plain.decode(ops, input).map(p -> p.mapFirst(Of::new));
            String type = ops.getStringValue(typeValue).result().orElse(null);
            if (type == null) return DataResult.error(() -> "biomes: \"type\" is not a string");
            switch (type) {
                case "forge:any":
                    return DataResult.success(Pair.of(new Any(), input));
                case "forge:and":
                case "forge:or": {
                    T values = map.get("values");
                    if (values == null) return DataResult.error(() -> type + " needs \"values\"");
                    return this.listOf().parse(ops, values).map(l -> Pair.of(type.equals("forge:and") ? new And(List.copyOf(l)) : new Or(List.copyOf(l)), input));
                }
                case "forge:not": {
                    T value = map.get("value");
                    if (value == null) return DataResult.error(() -> "forge:not needs \"value\"");
                    return this.parse(ops, value).map(b -> Pair.of(new Not(b), input));
                }
                default:
                    return DataResult.error(() -> "unknown holder set type " + type);
            }
        }

        @Override
        public <T> DataResult<T> encode(Biomes input, DynamicOps<T> ops, T prefix) {
            if (input instanceof Of of) return plain.encode(of.set(), ops, prefix);
            return DataResult.error(() -> "Forge's holder set types are read only: " + input);
        }
    };

    private static final Codec<HolderSet<PlacedFeature>> FEATURES = PlacedFeature.LIST_CODEC;

    // ---- Forge's modifiers ----

    /** forge:none. */
    public record None() implements BiomeModifier {
        public static final Codec<None> CODEC = MapCodec.unit(new None()).codec();

        @Override
        public Codec<? extends BiomeModifier> codec() {
            return CODEC;
        }
    }

    /** forge:add_features. */
    public record AddFeatures(Biomes biomes, HolderSet<PlacedFeature> features, GenerationStep.Decoration step) implements BiomeModifier {
        public static final Codec<AddFeatures> CODEC = RecordCodecBuilder.create(i -> i.group(
                BIOMES.fieldOf("biomes").forGetter(AddFeatures::biomes),
                FEATURES.fieldOf("features").forGetter(AddFeatures::features),
                GenerationStep.Decoration.CODEC.fieldOf("step").forGetter(AddFeatures::step)).apply(i, AddFeatures::new));

        @Override
        public Codec<? extends BiomeModifier> codec() {
            return CODEC;
        }
    }

    /** forge:remove_features. */
    public record RemoveFeatures(Biomes biomes, HolderSet<PlacedFeature> features, Set<GenerationStep.Decoration> steps) implements BiomeModifier {
        private static final Codec<Set<GenerationStep.Decoration>> STEPS = Codec.either(GenerationStep.Decoration.CODEC.listOf(), GenerationStep.Decoration.CODEC)
                .xmap(e -> e.map(Set::copyOf, Set::of), s -> Either.left(List.copyOf(s)));
        public static final Codec<RemoveFeatures> CODEC = RecordCodecBuilder.create(i -> i.group(
                BIOMES.fieldOf("biomes").forGetter(RemoveFeatures::biomes),
                FEATURES.fieldOf("features").forGetter(RemoveFeatures::features),
                STEPS.optionalFieldOf("steps", EnumSet.allOf(GenerationStep.Decoration.class)).forGetter(RemoveFeatures::steps)).apply(i, RemoveFeatures::new));

        @Override
        public Codec<? extends BiomeModifier> codec() {
            return CODEC;
        }
    }

    /** One spawner of forge:add_spawns, as 1.20.1's MobSpawnSettings.SpawnerData read it. */
    public record Spawner(EntityType<?> type, int weight, int minCount, int maxCount) {
        public static final Codec<Spawner> CODEC = RecordCodecBuilder.<Spawner>create(i -> i.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("type").forGetter(Spawner::type),
                Codec.INT.fieldOf("weight").forGetter(Spawner::weight),
                Codec.INT.fieldOf("minCount").forGetter(Spawner::minCount),
                Codec.INT.fieldOf("maxCount").forGetter(Spawner::maxCount)).apply(i, Spawner::new))
                .validate(s -> s.weight < 0 ? DataResult.error(() -> "Weight should be >= 0")
                        : s.minCount > s.maxCount ? DataResult.error(() -> "minCount can't be bigger than maxCount") : DataResult.success(s));
    }

    /** forge:add_spawns. */
    public record AddSpawns(Biomes biomes, List<Spawner> spawners) implements BiomeModifier {
        private static final Codec<List<Spawner>> SPAWNERS = Codec.either(Spawner.CODEC.listOf(), Spawner.CODEC)
                .xmap(e -> e.map(Function.identity(), List::of), Either::left);
        public static final Codec<AddSpawns> CODEC = RecordCodecBuilder.create(i -> i.group(
                BIOMES.fieldOf("biomes").forGetter(AddSpawns::biomes),
                SPAWNERS.fieldOf("spawners").forGetter(AddSpawns::spawners)).apply(i, AddSpawns::new));

        @Override
        public Codec<? extends BiomeModifier> codec() {
            return CODEC;
        }
    }

    /** forge:remove_spawns. */
    public record RemoveSpawns(Biomes biomes, HolderSet<EntityType<?>> entityTypes) implements BiomeModifier {
        public static final Codec<RemoveSpawns> CODEC = RecordCodecBuilder.create(i -> i.group(
                BIOMES.fieldOf("biomes").forGetter(RemoveSpawns::biomes),
                RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).fieldOf("entity_types").forGetter(RemoveSpawns::entityTypes)).apply(i, RemoveSpawns::new));

        @Override
        public Codec<? extends BiomeModifier> codec() {
            return CODEC;
        }
    }

    /** The phase Forge ran a modifier of its own types in; null for forge:none and types of mods. */
    public static BiomeModifier.Phase phase(BiomeModifier m) {
        if (m instanceof AddFeatures || m instanceof AddSpawns) return BiomeModifier.Phase.ADD;
        if (m instanceof RemoveFeatures || m instanceof RemoveSpawns) return BiomeModifier.Phase.REMOVE;
        return null;
    }

    /** Whether Forge would have had the modifier change this biome in this phase. */
    public static boolean selects(BiomeModifier m, BiomeModifier.Phase phase, Holder<Biome> biome) {
        if (phase(m) == null && !(m instanceof None)) return phase == BiomeModifier.Phase.ADD && !modded(m, biome).isEmpty();
        if (phase(m) != phase) return false;
        Biomes b = m instanceof AddFeatures a ? a.biomes() : m instanceof RemoveFeatures r ? r.biomes()
                : m instanceof AddSpawns s ? s.biomes() : ((RemoveSpawns) m).biomes();
        return b.contains(biome);
    }

    private static final Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * screens33: what a mod's own modifier type adds to the biome: its modify() for every phase, as Forge called it,
     * with a builder that records additions. A type that needs more of Forge's builder is logged once and left out.
     */
    public static List<java.util.Map.Entry<GenerationStep.Decoration, Holder<PlacedFeature>>> modded(BiomeModifier m, Holder<Biome> biome) {
        var builder = new net.minecraftforge.common.world.ModifiableBiomeInfo.BiomeInfo.Builder();
        try {
            for (BiomeModifier.Phase p : BiomeModifier.Phase.values()) m.modify(biome, p, builder);
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(m.getClass())) LOG.error("UniversalCraft: the biome modifier type {} could not run; what it adds will not generate", m.getClass().getName(), e);
            return List.of();
        }
        return builder.getGenerationSettings().universalcraft$added();
    }

    /** The registry of modifier codecs, with Forge's own; made, and listed among the game's registries, on first use. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized Registry<Codec<? extends BiomeModifier>> serializers() {
        if (serializers != null) return serializers;
        serializers = new MappedRegistry<>(SERIALIZERS_KEY, Lifecycle.stable());
        Registry.register(serializers, ResourceLocation.fromNamespaceAndPath("forge", "none"), None.CODEC);
        Registry.register(serializers, ResourceLocation.fromNamespaceAndPath("forge", "add_features"), AddFeatures.CODEC);
        Registry.register(serializers, ResourceLocation.fromNamespaceAndPath("forge", "remove_features"), RemoveFeatures.CODEC);
        Registry.register(serializers, ResourceLocation.fromNamespaceAndPath("forge", "add_spawns"), AddSpawns.CODEC);
        Registry.register(serializers, ResourceLocation.fromNamespaceAndPath("forge", "remove_spawns"), RemoveSpawns.CODEC);
        try {
            Registry.register((Registry) BuiltInRegistries.REGISTRY, SERIALIZERS_KEY.location(), serializers);
        } catch (IllegalStateException frozen) {
            // Without Fabric API the game's registries close before mods start; the modifiers are not applied then anyway.
        }
        return serializers;
    }

    /** Called once at start (Biomes26Bootstrap). */
    public static void init() {
        serializers();
        var loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        if (!loader.isModLoaded("fabric-biome-api-v1") || !loader.isModLoaded("fabric-registry-sync-v0")) {
            LOG.error("UniversalCraft: Fabric API (its biome and registry modules) is not installed, so Forge mods' biome modifiers"
                    + " (data/*/forge/biome_modifier) are not applied: their ores, features and mob spawns will not generate");
            return;
        }
        ForgeBiomesFabric.init();
    }
}
