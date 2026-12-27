package dev.universalcraft.api;

import java.util.Objects;
import java.util.function.Consumer;

/** How a new block and its item behave. Each setter returns this object. */
public final class UBlockSettings {
    private float strength = 1.5f;
    private int light;
    private USound sound = USound.STONE;
    private int maxStack = 64;
    private Consumer<UBlockUse> onUse;

    /** Settings for a block as hard as stone, dark, with stone sounds, that any tool or a hand can break. */
    public UBlockSettings() { }

    /** How long it takes to break and how well it stands explosions: 0 breaks at once, stone is 1.5. */
    public UBlockSettings strength(float value) {
        if (!(value >= 0)) throw new IllegalArgumentException("strength must be 0 or more, not " + value);
        strength = value;
        return this;
    }

    /** The light it gives off, 0 to 15. */
    public UBlockSettings light(int level) {
        if (level < 0 || level > 15) throw new IllegalArgumentException("light must be 0 to 15, not " + level);
        light = level;
        return this;
    }

    /** What it sounds like to step on, place and break. */
    public UBlockSettings sound(USound value) {
        sound = Objects.requireNonNull(value, "sound");
        return this;
    }

    /** How many of its item fit in one slot, 1 to 99. */
    public UBlockSettings maxStack(int count) {
        if (count < 1 || count > 99) throw new IllegalArgumentException("maxStack must be 1 to 99, not " + count);
        maxStack = count;
        return this;
    }

    /** What happens when a player right-clicks the placed block; see {@link UBlockUse}. */
    public UBlockSettings onUse(Consumer<UBlockUse> handler) {
        onUse = Objects.requireNonNull(handler, "onUse");
        return this;
    }

    /** The strength. */
    public float strength() {
        return strength;
    }

    /** The light level. */
    public int light() {
        return light;
    }

    /** The sounds. */
    public USound sound() {
        return sound;
    }

    /** The stack size of the block's item. */
    public int maxStack() {
        return maxStack;
    }

    /** The right-click handler, or null. */
    public Consumer<UBlockUse> onUse() {
        return onUse;
    }
}