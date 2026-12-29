package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.forge.VanillaRegistry;
import java.lang.reflect.Constructor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraftforge.registries.IForgeRegistry;

/** World generation of 26.2 and older on 26.3 and later (world26; see W26Feature). */
public final class W26World {
    private W26World() { }

    /** Registries.CONFIGURED_FEATURE: the configured features are the registry FEATURE now. */
    public static ResourceKey<?> configuredFeatureKey() {
        return Registries.FEATURE;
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
    static <T> MapCodec<T> map(Codec<T> codec) {
        return codec instanceof MapCodec.MapCodecCodec<T> m ? m.codec() : MapCodec.assumeMapUnsafe(codec);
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
