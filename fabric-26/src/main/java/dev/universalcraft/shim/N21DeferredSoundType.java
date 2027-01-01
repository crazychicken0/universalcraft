package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** NeoForge 1.21.1's sound type keeps registry-backed events lazy; 26.4's old-sound bridge needs a subtype. */
public final class N21DeferredSoundType extends OldSoundType {
    private final Supplier<SoundEvent> breakSound;
    private final Supplier<SoundEvent> stepSound;
    private final Supplier<SoundEvent> placeSound;
    private final Supplier<SoundEvent> hitSound;
    private final Supplier<SoundEvent> fallSound;

    public N21DeferredSoundType(float volume, float pitch, Supplier<SoundEvent> breakSound,
                                Supplier<SoundEvent> stepSound, Supplier<SoundEvent> placeSound,
                                Supplier<SoundEvent> hitSound, Supplier<SoundEvent> fallSound) {
        super(volume, pitch, null, null, null, null, null);
        this.breakSound = breakSound;
        this.stepSound = stepSound;
        this.placeSound = placeSound;
        this.hitSound = hitSound;
        this.fallSound = fallSound;
    }

    @Override public SoundEvent getBreakSound() { return breakSound.get(); }
    @Override public SoundEvent getStepSound() { return stepSound.get(); }
    @Override public SoundEvent getPlaceSound() { return placeSound.get(); }
    @Override public SoundEvent getHitSound() { return hitSound.get(); }
    @Override public SoundEvent getFallSound() { return fallSound.get(); }
}
