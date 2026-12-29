package net.minecraftforge.common.util;

import dev.universalcraft.shim.OldSoundType;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** A sound type whose sounds are asked for when used, since a mod registers them after its blocks are made. */
public class ForgeSoundType extends OldSoundType {
    private final Supplier<SoundEvent> breakSound, stepSound, placeSound, hitSound, fallSound;

    public ForgeSoundType(float volume, float pitch, Supplier<SoundEvent> breakSound, Supplier<SoundEvent> stepSound,
            Supplier<SoundEvent> placeSound, Supplier<SoundEvent> hitSound, Supplier<SoundEvent> fallSound) {
        super(volume, pitch, null, null, null, null, null);
        this.breakSound = breakSound;
        this.stepSound = stepSound;
        this.placeSound = placeSound;
        this.hitSound = hitSound;
        this.fallSound = fallSound;
    }

    @Override
    public SoundEvent getBreakSound() {
        return breakSound.get();
    }

    @Override
    public SoundEvent getStepSound() {
        return stepSound.get();
    }

    @Override
    public SoundEvent getPlaceSound() {
        return placeSound.get();
    }

    @Override
    public SoundEvent getHitSound() {
        return hitSound.get();
    }

    @Override
    public SoundEvent getFallSound() {
        return fallSound.get();
    }
}
