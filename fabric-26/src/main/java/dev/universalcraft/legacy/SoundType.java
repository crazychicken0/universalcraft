package dev.universalcraft.legacy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

/** The sounds of a block. The game takes them as one of its own sets; a set a mod puts together sounds like stone there. */
public class SoundType {
    public static final SoundType field_185848_a = of(BlockSoundSets.WOOD, "wood");
    public static final SoundType field_185850_c = of(BlockSoundSets.GRASS, "grass");
    public static final SoundType field_185851_d = of(BlockSoundSets.STONE, "stone");
    public static final SoundType field_185852_e = of(BlockSoundSets.METAL, "metal");
    public static final SoundType field_185853_f = of(BlockSoundSets.GLASS, "glass");
    public static final SoundType field_185854_g = of(BlockSoundSets.WOOL, "wool");
    public static final SoundType field_185858_k = of(BlockSoundSets.ANVIL, "anvil");

    /** The game's set, or stone's. */
    ResourceKey<BlockSoundSet> key = BlockSoundSets.STONE;
    private final float volume, pitch;
    private final SoundEvent breaking, step, place, hit, fall;

    public SoundType(float volume, float pitch, SoundEvent breaking, SoundEvent step, SoundEvent place, SoundEvent hit, SoundEvent fall) {
        this.volume = volume;
        this.pitch = pitch;
        this.breaking = breaking;
        this.step = step;
        this.place = place;
        this.hit = hit;
        this.fall = fall;
    }

    private static SoundType of(ResourceKey<BlockSoundSet> key, String name) {
        SoundType type = new SoundType(1, 1, event(name, "break"), event(name, "step"), event(name, "place"), event(name, "hit"), event(name, "fall"));
        type.key = key;
        return type;
    }

    private static SoundEvent event(String block, String what) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace("block." + block + "." + what));
    }

    public float func_185843_a() {
        return volume;
    }

    public float func_185847_b() {
        return pitch;
    }

    public SoundEvent func_185845_c() {
        return breaking;
    }

    public SoundEvent func_185844_d() {
        return step;
    }

    public SoundEvent func_185841_e() {
        return place;
    }

    public SoundEvent func_185846_f() {
        return hit;
    }

    public SoundEvent func_185842_g() {
        return fall;
    }
}
