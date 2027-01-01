package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Function;
import dev.universalcraft.forge.VanillaRegistry;
import dev.universalcraft.world.BlockDescriptionAccess;
import dev.universalcraft.world.mixin26.W26SavedDataStorageAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.InclusiveRange;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.SavedDataStorage;

/** World generation of 26.2 and older on 26.3 and later (world26; see W26Feature). */
public final class W26World {
    private W26World() { }

    /** Registries.CONFIGURED_FEATURE: the configured features are the registry FEATURE now. */
    public static ResourceKey<?> configuredFeatureKey() {
        return Registries.FEATURE;
    }

    /** Spawn eggs now get their entity type and colours from item data rather than constructor arguments. */
    public static SpawnEggItem spawnEgg(EntityType<?> type, int background, int highlight, Item.Properties properties) {
        return new SpawnEggItem(coloredSpawnEggProperties(type, background, highlight, properties));
    }

    public static Item.Properties coloredSpawnEggProperties(EntityType<?> type, int background, int highlight, Item.Properties properties) {
        return LegacyEggColors.remember(spawnEggProperties(type, properties), background, highlight);
    }

    /** 26.4 moved the default entity type from SpawnEggItem's constructor onto the item's properties. */
    public static Item.Properties spawnEggProperties(EntityType<?> type, Item.Properties properties) {
        return type == null ? properties : properties.spawns(type);
    }

    /** The pack format is now a supported PackFormat range instead of a version number and optional integer range. */
    public static InclusiveRange<PackFormat> packFormats(int packFormat, Optional<InclusiveRange<Integer>> supported) {
        if (supported.isPresent()) {
            InclusiveRange<Integer> range = supported.get();
            return new InclusiveRange<>(PackFormat.of(range.minInclusive()), PackFormat.of(range.maxInclusive()));
        }
        return new InclusiveRange<>(PackFormat.of(packFormat));
    }

    /** EitherHolder and the tooltip flag were removed; the component now holds a song holder directly. */
    @SuppressWarnings("unchecked")
    public static JukeboxPlayable jukeboxPlayable(Object eitherHolder, boolean showInTooltip) {
        if (eitherHolder instanceof Holder<?> holder) return new JukeboxPlayable((Holder<JukeboxSong>) holder);
        if (eitherHolder instanceof Optional<?> optional && optional.orElse(null) instanceof Holder<?> holder)
            return new JukeboxPlayable((Holder<JukeboxSong>) holder);
        if (eitherHolder instanceof JukeboxSong song) return new JukeboxPlayable(Holder.direct(song));
        try {
            Object possibleHolder = null;
            ResourceKey<JukeboxSong> key = null;
            java.lang.reflect.Field[] fields = eitherHolder.getClass().getDeclaredFields();
            for (java.lang.reflect.Field field : fields) {
                field.setAccessible(true);
                Object value = field.get(eitherHolder);
                if (value instanceof Optional<?>) possibleHolder = value;
                else if (value instanceof Holder<?>) possibleHolder = Optional.of(value);
                else if (value instanceof ResourceKey<?>) key = (ResourceKey<JukeboxSong>) value;
                else if (value instanceof net.minecraft.resources.Identifier identifier)
                    key = ResourceKey.create(Registries.JUKEBOX_SONG, identifier);
            }
            if (possibleHolder instanceof Optional<?> optional && optional.isPresent())
                return new JukeboxPlayable((Holder<JukeboxSong>) optional.get());
            if (eitherHolder instanceof ResourceKey<?> resourceKey) key = (ResourceKey<JukeboxSong>) resourceKey;
            if (key == null) throw new IllegalArgumentException("Legacy jukebox song carrier " + eitherHolder.getClass().getName()
                    + " has no holder or key; fields=" + java.util.Arrays.stream(fields)
                    .map(f -> f.getName() + ":" + f.getType().getName()).toList());
            net.minecraft.core.Registry<JukeboxSong> songs = (net.minecraft.core.Registry<JukeboxSong>)
                    BuiltInRegistries.REGISTRY.getValue(Registries.JUKEBOX_SONG.registry());
            if (songs != null) {
                Optional<Holder.Reference<JukeboxSong>> registered = songs.get(key);
                if (registered.isPresent()) return new JukeboxPlayable(registered.get());
            }
            // Jukebox songs are a datapack registry, so their holders do not exist yet while deferred item
            // registrations are being drained. Keep the registry key in an unbound holder; registry-aware
            // component codecs resolve it after the server has loaded its registries.
            Holder.Reference<JukeboxSong> pending = Holder.Reference.createStandAlone(new HolderOwner<>() { }, key);
            return new JukeboxPlayable(pending);
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException("Cannot read a legacy jukebox song holder", e);
        }
    }

    /** BlockStateParser now asks for the narrower HolderGetter API. */
    @SuppressWarnings("unchecked")
    public static BlockStateParser.BlockResult parseForBlock(Object lookup, StringReader reader, boolean allowNbt)
            throws CommandSyntaxException {
        return BlockStateParser.parseForBlock((HolderGetter<Block>) lookup, reader, allowNbt);
    }

    @SuppressWarnings("unchecked")
    public static BlockStateParser.BlockResult parseForBlockString(Object lookup, String input, boolean allowNbt)
            throws CommandSyntaxException {
        return BlockStateParser.parseForBlock((HolderGetter<Block>) lookup, input, allowNbt);
    }

    /** NameChanger writes the old Block description field after construction; 26.4 stores it on BlockBehaviour. */
    public static void setBlockDescriptionId(Object block, String descriptionId) {
        ((BlockDescriptionAccess) block).universalcraft$setDescriptionId(descriptionId);
    }

    /** VerticalAnchor.resolveY(PlacementContext): placement contexts now carry the anchor context directly. */
    public static int resolveAnchorY(VerticalAnchor anchor, Object context) {
        if (context instanceof PlacementContext placement) return anchor.resolveY(placement.verticalAnchorContext());
        if (context instanceof VerticalAnchor.Context anchorContext) return anchor.resolveY(anchorContext);
        throw new IllegalArgumentException("Cannot resolve a vertical anchor from " + context);
    }

    /** Registries.FEATURE as old mods meant it: the feature types, which are the registry FEATURE_TYPE now. */
    public static net.minecraft.core.Registry<?> featureTypeRegistry() {
        return net.minecraft.core.registries.BuiltInRegistries.FEATURE_TYPE;
    }

    public static ResourceKey<?> featureTypeKey() {
        return Registries.FEATURE_TYPE;
    }

    /** Forge's ForgeRegistries.FEATURES: the feature types. Old types are their codecs (W26Feature), so they fit. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IForgeRegistry features() {
        return new VanillaRegistry(BuiltInRegistries.FEATURE_TYPE);
    }

    /** new ConfiguredFeature(feature, config). */
    public static Feature configured(W26Feature<?> feature, W26FeatureConfiguration config) {
        return new W26ConfiguredFeature(feature, config);
    }

    /** ConfiguredFeature.config(): the old type moved to its own wrapper since 26.3. */
    public static W26FeatureConfiguration featureConfig(Feature feature) {
        // A feature introduced by the 26.3+ game is already its own configuration and has no old config object.
        return feature instanceof W26ConfiguredFeature configured ? configured.config() : W26FeatureConfiguration.NONE;
    }

    /**
     * BlockStateProvider.getState(random, pos): providers are given the level now. Old code did not have it to give; while
     * an old feature places, it is that feature's level (null elsewhere, which only providers that read it mind).
     */
    public static BlockState providerState(BlockStateProvider provider, RandomSource random, BlockPos pos) {
        return provider.getState(W26Feature.placing(), random, pos);
    }

    /**
     * BlockStateProvider.CODEC of 26.2 and older read a provider with its type; since 26.3 that field reads a Holder (a
     * provider may be named data now) and the old codec is TYPED_CODEC.
     */
    public static Codec<BlockStateProvider> providerCodec() {
        return BlockStateProvider.TYPED_CODEC;
    }

    /** SoundEvents fields that hold a Holder now, such as BLAZE_SHOOT: the sound itself, as they held before. */
    public static SoundEvent soundValue(Holder<SoundEvent> sound) {
        return sound.value();
    }

    /** The map form of a codec, as the type registries want it: the codec's own if it has one. */
    public static <T> MapCodec<T> map(Codec<T> codec) {
        return codec instanceof MapCodec.MapCodecCodec<T> m ? m.codec() : MapCodec.assumeMapUnsafe(codec);
    }

    /** 26.4 takes the saved-data path where older versions took its name. */
    public static net.minecraft.nbt.CompoundTag readTagFromDisk(SavedDataStorage storage, String name, DataFixTypes type, int version)
            throws IOException {
        Path dataFile = ((W26SavedDataStorageAccess) storage).universalcraft$dataFolder().resolve(name + ".dat");
        return storage.readTagFromDisk(dataFile, type, version);
    }

    /** DFU's MapCodec.codec() bridge was removed; retain the codec wrapper older mods expect. */
    public static <T> Codec<T> mapCodec(MapCodec<T> codec) {
        return new MapCodec.MapCodecCodec<>(codec);
    }

    /** Some carried DFU call sites return MapCodec directly; 26.4 removed that identity method too. */
    public static <T> MapCodec<T> mapCodecValue(MapCodec<T> codec) {
        return codec;
    }

    /** 1.20's ExtraCodecs string resolver moved to DataFixerUpper's Codec. */
    public static <T> Codec<T> stringResolverCodec(Function<T, String> toString, Function<String, T> fromString) {
        return Codec.stringResolver(toString, fromString);
    }

    /** new RootPlacerType(codec): the constructor is private on 26.4 and takes the map codec. */
    @SuppressWarnings("unchecked")
    public static RootPlacerType<?> rootPlacerType(Codec<?> codec) {
        return make(RootPlacerType.class, map(codec));
    }

    /** new TreeDecoratorType(codec), the same. */
    @SuppressWarnings("unchecked")
    public static TreeDecoratorType<?> treeDecoratorType(Codec<?> codec) {
        return make(TreeDecoratorType.class, map(codec));
    }

    private static <T> T make(Class<T> type, MapCodec<?> codec) {
        try {
            Constructor<T> c = type.getDeclaredConstructor(MapCodec.class);
            c.setAccessible(true);
            return c.newInstance(codec);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot make a " + type.getSimpleName(), e);
        }
    }
}
