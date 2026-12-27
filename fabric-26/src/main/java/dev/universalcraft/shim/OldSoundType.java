package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Stands in on 26.4 for SoundType, which 26.4 replaced by BlockSoundSet, a registry filled from data. The game's own
 * sound types are the game's sets (their numbers and sounds as the game defines them); a mod's own is given to its
 * blocks directly (see OldSoundBlockMixin). The members keep the names they had in 1.20.1.
 */
public class OldSoundType {
    private static final Map<ResourceKey<BlockSoundSet>, BlockSoundSet> GAME = gameSets();
    private static final SoundEvent NONE = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("intentionally_empty"));

    public static final OldSoundType EMPTY = empty();
    public static final OldSoundType WOOD = vanilla("WOOD");
    public static final OldSoundType GRAVEL = vanilla("GRAVEL");
    public static final OldSoundType GRASS = vanilla("GRASS");
    public static final OldSoundType LILY_PAD = vanilla("LILY_PAD");
    public static final OldSoundType STONE = vanilla("STONE");
    public static final OldSoundType METAL = vanilla("METAL");
    public static final OldSoundType GLASS = vanilla("GLASS");
    public static final OldSoundType WOOL = vanilla("WOOL");
    public static final OldSoundType SAND = vanilla("SAND");
    public static final OldSoundType SNOW = vanilla("SNOW");
    public static final OldSoundType POWDER_SNOW = vanilla("POWDER_SNOW");
    public static final OldSoundType LADDER = vanilla("LADDER");
    public static final OldSoundType ANVIL = vanilla("ANVIL");
    public static final OldSoundType SLIME_BLOCK = vanilla("SLIME_BLOCK");
    public static final OldSoundType HONEY_BLOCK = vanilla("HONEY_BLOCK");
    public static final OldSoundType WET_GRASS = vanilla("WET_GRASS");
    public static final OldSoundType CORAL_BLOCK = vanilla("CORAL_BLOCK");
    public static final OldSoundType BAMBOO = vanilla("BAMBOO");
    public static final OldSoundType BAMBOO_SAPLING = vanilla("BAMBOO_SAPLING");
    public static final OldSoundType SCAFFOLDING = vanilla("SCAFFOLDING");
    public static final OldSoundType SWEET_BERRY_BUSH = vanilla("SWEET_BERRY_BUSH");
    public static final OldSoundType CROP = vanilla("CROP");
    public static final OldSoundType HARD_CROP = vanilla("HARD_CROP");
    public static final OldSoundType VINE = vanilla("VINE");
    public static final OldSoundType NETHER_WART = vanilla("NETHER_WART");
    public static final OldSoundType LANTERN = vanilla("LANTERN");
    public static final OldSoundType STEM = vanilla("STEM");
    public static final OldSoundType NYLIUM = vanilla("NYLIUM");
    public static final OldSoundType FUNGUS = vanilla("FUNGUS");
    public static final OldSoundType ROOTS = vanilla("ROOTS");
    public static final OldSoundType SHROOMLIGHT = vanilla("SHROOMLIGHT");
    public static final OldSoundType WEEPING_VINES = vanilla("WEEPING_VINES");
    /** 1.20.1 made it the weeping vines' sounds at half pitch; 26.4 has no set of its own for it. */
    public static final OldSoundType TWISTING_VINES = WEEPING_VINES.withPitch(0.5F);
    public static final OldSoundType SOUL_SAND = vanilla("SOUL_SAND");
    public static final OldSoundType SOUL_SOIL = vanilla("SOUL_SOIL");
    public static final OldSoundType BASALT = vanilla("BASALT");
    public static final OldSoundType WART_BLOCK = vanilla("WART_BLOCK");
    public static final OldSoundType NETHERRACK = vanilla("NETHERRACK");
    public static final OldSoundType NETHER_BRICKS = vanilla("NETHER_BRICKS");
    public static final OldSoundType NETHER_SPROUTS = vanilla("NETHER_SPROUTS");
    public static final OldSoundType NETHER_ORE = vanilla("NETHER_ORE");
    public static final OldSoundType BONE_BLOCK = vanilla("BONE_BLOCK");
    public static final OldSoundType NETHERITE_BLOCK = vanilla("NETHERITE_BLOCK");
    public static final OldSoundType ANCIENT_DEBRIS = vanilla("ANCIENT_DEBRIS");
    public static final OldSoundType LODESTONE = vanilla("LODESTONE");
    public static final OldSoundType CHAIN = vanilla("CHAIN");
    public static final OldSoundType NETHER_GOLD_ORE = vanilla("NETHER_GOLD_ORE");
    public static final OldSoundType GILDED_BLACKSTONE = vanilla("GILDED_BLACKSTONE");
    public static final OldSoundType CANDLE = vanilla("CANDLE");
    public static final OldSoundType AMETHYST = vanilla("AMETHYST_BLOCK");
    public static final OldSoundType AMETHYST_CLUSTER = vanilla("AMETHYST_CLUSTER");
    public static final OldSoundType SMALL_AMETHYST_BUD = vanilla("SMALL_AMETHYST_BUD");
    public static final OldSoundType MEDIUM_AMETHYST_BUD = vanilla("MEDIUM_AMETHYST_BUD");
    public static final OldSoundType LARGE_AMETHYST_BUD = vanilla("LARGE_AMETHYST_BUD");
    public static final OldSoundType TUFF = vanilla("TUFF");
    public static final OldSoundType CALCITE = vanilla("CALCITE");
    public static final OldSoundType DRIPSTONE_BLOCK = vanilla("DRIPSTONE_BLOCK");
    public static final OldSoundType POINTED_DRIPSTONE = vanilla("POINTED_DRIPSTONE");
    public static final OldSoundType COPPER = vanilla("COPPER");
    public static final OldSoundType CAVE_VINES = vanilla("CAVE_VINES");
    public static final OldSoundType SPORE_BLOSSOM = vanilla("SPORE_BLOSSOM");
    public static final OldSoundType AZALEA = vanilla("AZALEA");
    public static final OldSoundType FLOWERING_AZALEA = vanilla("FLOWERING_AZALEA");
    public static final OldSoundType MOSS_CARPET = vanilla("MOSS_CARPET");
    public static final OldSoundType PINK_PETALS = vanilla("PINK_PETALS");
    public static final OldSoundType MOSS = vanilla("MOSS");
    public static final OldSoundType BIG_DRIPLEAF = vanilla("BIG_DRIPLEAF");
    public static final OldSoundType SMALL_DRIPLEAF = vanilla("SMALL_DRIPLEAF");
    public static final OldSoundType ROOTED_DIRT = vanilla("ROOTED_DIRT");
    public static final OldSoundType HANGING_ROOTS = vanilla("HANGING_ROOTS");
    public static final OldSoundType AZALEA_LEAVES = vanilla("AZALEA_LEAVES");
    public static final OldSoundType SCULK_SENSOR = vanilla("SCULK_SENSOR");
    public static final OldSoundType SCULK_CATALYST = vanilla("SCULK_CATALYST");
    public static final OldSoundType SCULK = vanilla("SCULK");
    public static final OldSoundType SCULK_VEIN = vanilla("SCULK_VEIN");
    public static final OldSoundType SCULK_SHRIEKER = vanilla("SCULK_SHRIEKER");
    public static final OldSoundType GLOW_LICHEN = vanilla("GLOW_LICHEN");
    public static final OldSoundType DEEPSLATE = vanilla("DEEPSLATE");
    public static final OldSoundType DEEPSLATE_BRICKS = vanilla("DEEPSLATE_BRICKS");
    public static final OldSoundType DEEPSLATE_TILES = vanilla("DEEPSLATE_TILES");
    public static final OldSoundType POLISHED_DEEPSLATE = vanilla("POLISHED_DEEPSLATE");
    public static final OldSoundType FROGLIGHT = vanilla("FROGLIGHT");
    public static final OldSoundType FROGSPAWN = vanilla("FROGSPAWN");
    public static final OldSoundType MANGROVE_ROOTS = vanilla("MANGROVE_ROOTS");
    public static final OldSoundType MUDDY_MANGROVE_ROOTS = vanilla("MUDDY_MANGROVE_ROOTS");
    public static final OldSoundType MUD = vanilla("MUD");
    public static final OldSoundType MUD_BRICKS = vanilla("MUD_BRICKS");
    public static final OldSoundType PACKED_MUD = vanilla("PACKED_MUD");
    public static final OldSoundType HANGING_SIGN = vanilla("HANGING_SIGN");
    public static final OldSoundType NETHER_WOOD_HANGING_SIGN = vanilla("NETHER_WOOD_HANGING_SIGN");
    public static final OldSoundType BAMBOO_WOOD_HANGING_SIGN = vanilla("BAMBOO_WOOD_HANGING_SIGN");
    public static final OldSoundType BAMBOO_WOOD = vanilla("BAMBOO_WOOD");
    public static final OldSoundType NETHER_WOOD = vanilla("NETHER_WOOD");
    public static final OldSoundType CHERRY_WOOD = vanilla("CHERRY_WOOD");
    public static final OldSoundType CHERRY_SAPLING = vanilla("CHERRY_SAPLING");
    public static final OldSoundType CHERRY_LEAVES = vanilla("CHERRY_LEAVES");
    public static final OldSoundType CHERRY_WOOD_HANGING_SIGN = vanilla("CHERRY_WOOD_HANGING_SIGN");
    public static final OldSoundType CHISELED_BOOKSHELF = vanilla("CHISELED_BOOKSHELF");
    public static final OldSoundType SUSPICIOUS_SAND = vanilla("SUSPICIOUS_SAND");
    public static final OldSoundType SUSPICIOUS_GRAVEL = vanilla("SUSPICIOUS_GRAVEL");
    public static final OldSoundType DECORATED_POT = vanilla("DECORATED_POT");
    public static final OldSoundType DECORATED_POT_CRACKED = vanilla("DECORATED_POT_CRACKED");

    public final float volume;
    public final float pitch;
    private final SoundEvent breakSound;
    private final SoundEvent stepSound;
    private final SoundEvent placeSound;
    private final SoundEvent hitSound;
    private final SoundEvent fallSound;
    /** The game's set this stands for, or null for a mod's own (and EMPTY). */
    private final @Nullable ResourceKey<BlockSoundSet> key;
    private BlockSoundSet set;

    public OldSoundType(float volume, float pitch, SoundEvent breakSound, SoundEvent stepSound, SoundEvent placeSound, SoundEvent hitSound, SoundEvent fallSound) {
        this(volume, pitch, breakSound, stepSound, placeSound, hitSound, fallSound, null);
    }

    private OldSoundType(float volume, float pitch, SoundEvent breakSound, SoundEvent stepSound, SoundEvent placeSound, SoundEvent hitSound, SoundEvent fallSound,
                         @Nullable ResourceKey<BlockSoundSet> key) {
        this.volume = volume;
        this.pitch = pitch;
        this.breakSound = breakSound;
        this.stepSound = stepSound;
        this.placeSound = placeSound;
        this.hitSound = hitSound;
        this.fallSound = fallSound;
        this.key = key;
    }

    public float getVolume() { return volume; }
    public float getPitch() { return pitch; }
    public SoundEvent getBreakSound() { return breakSound; }
    public SoundEvent getStepSound() { return stepSound; }
    public SoundEvent getPlaceSound() { return placeSound; }
    public SoundEvent getHitSound() { return hitSound; }
    public SoundEvent getFallSound() { return fallSound; }

    /** The game's set, if this is one of the game's sound types. */
    public @Nullable ResourceKey<BlockSoundSet> gameKey() {
        return key;
    }

    /** As a BlockSoundSet, made from what the getters answer (mods may override them). */
    public BlockSoundSet asSet() {
        if (set == null) {
            set = new BlockSoundSet(getVolume(), getPitch(), holder(getBreakSound()), holder(getStepSound()), holder(getPlaceSound()), holder(getHitSound()), holder(getFallSound()));
        }
        return set;
    }

    /** The old sound type of a set, for the game's sets those above, otherwise made from it. */
    public static OldSoundType of(BlockSoundSet set) {
        for (Map.Entry<ResourceKey<BlockSoundSet>, BlockSoundSet> e : GAME.entrySet()) {
            if (e.getValue().equals(set)) return from(e.getValue(), e.getKey());
        }
        return from(set, null);
    }

    /** client27: BlockState.getSoundType() of 1.20.1, which needed no level. */
    public static OldSoundType of(net.minecraft.world.level.block.state.BlockState state) {
        OldSoundType own = ((Custom) state.getBlock()).universalcraft$oldSound();
        if (own != null) return own;
        ResourceKey<BlockSoundSet> key = state.getSounds().orElse(null);
        return key != null && GAME.containsKey(key) ? from(GAME.get(key), key) : EMPTY;
    }

    /** Properties.sound(SoundType): the game's set by its key, a mod's own through OldSoundBlockMixin. */
    public static BlockBehaviour.Properties sound(BlockBehaviour.Properties properties, OldSoundType type) {
        if (type == EMPTY) return properties.noSound();
        if (type.gameKey() != null && type.getClass() == OldSoundType.class) return properties.sound(type.gameKey());
        ((Custom) properties).universalcraft$setOldSound(type);
        return properties;
    }

    /** Implemented by Properties and blocks through OldSoundBlockMixin. */
    public interface Custom {
        @Nullable OldSoundType universalcraft$oldSound();
        void universalcraft$setOldSound(@Nullable OldSoundType type);
    }

    private OldSoundType withPitch(float pitch) {
        return new OldSoundType(volume, pitch, breakSound, stepSound, placeSound, hitSound, fallSound, null);
    }

    private static Optional<Holder<SoundEvent>> holder(SoundEvent sound) {
        return sound == NONE ? Optional.empty() : Optional.of(Holder.direct(sound));
    }

    private static SoundEvent event(Optional<Holder<SoundEvent>> holder) {
        return holder.map(Holder::value).orElse(NONE);
    }

    private static OldSoundType from(BlockSoundSet set, @Nullable ResourceKey<BlockSoundSet> key) {
        return new OldSoundType(set.volume(), set.pitch(), event(set.breakSound()), event(set.stepSound()), event(set.placeSound()), event(set.hitSound()),
                event(set.fallSound()), key);
    }

    private static OldSoundType empty() {
        return new OldSoundType(1.0F, 1.0F, NONE, NONE, NONE, NONE, NONE, null);
    }

    @SuppressWarnings("unchecked")
    private static OldSoundType vanilla(String name) {
        try {
            ResourceKey<BlockSoundSet> key = (ResourceKey<BlockSoundSet>) BlockSoundSets.class.getField(name).get(null);
            BlockSoundSet set = GAME.get(key);
            if (set == null) throw new IllegalStateException("the game defines no sound set " + key);
            return from(set, key);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("no sound set " + name, e);
        }
    }

    /** The sets the game defines, as its bootstrap registers them. */
    private static Map<ResourceKey<BlockSoundSet>, BlockSoundSet> gameSets() {
        Map<ResourceKey<BlockSoundSet>, BlockSoundSet> sets = new HashMap<>();
        BlockSoundSets.bootstrap(new BootstrapContext<>() {
            @Override
            public Holder.Reference<BlockSoundSet> register(ResourceKey<BlockSoundSet> key, BlockSoundSet value) {
                sets.put(key, value);
                return Holder.Reference.createStandAlone(new net.minecraft.core.HolderOwner<>() { }, key);
            }

            @Override
            public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registry) {
                throw new UnsupportedOperationException("block sound sets look nothing up");
            }

            @Override
            public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registry) {
                return Stream.empty();
            }
        });
        return sets;
    }
}