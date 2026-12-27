package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * UI sounds until 1.21.11 (gui3-26.rules). Then forUI took a sound and a pitch, at volume 0.25, and the sound could be
 * a plain SoundEvent; 26.4 keeps only the Holder forms (pitch, then volume). SoundEvents.UI_BUTTON_CLICK was a
 * Holder.Reference; it is declared a Holder now.
 */
public final class GuiSounds {
    private GuiSounds() {}

    private static final float UI_VOLUME = 0.25F;

    public static SimpleSoundInstance forUIHolder(Holder<SoundEvent> sound, float pitch) {
        return SimpleSoundInstance.forUI(sound, pitch, UI_VOLUME);
    }

    public static SimpleSoundInstance forUISound(SoundEvent sound, float pitch) {
        return SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), pitch, UI_VOLUME);
    }

    public static SimpleSoundInstance forUISoundVolume(SoundEvent sound, float pitch, float volume) {
        return SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), pitch, volume);
    }

    public static Holder.Reference<SoundEvent> buttonClick() {
        Holder<SoundEvent> h = SoundEvents.UI_BUTTON_CLICK;
        if (h instanceof Holder.Reference<SoundEvent> r) return r;
        return (Holder.Reference<SoundEvent>) BuiltInRegistries.SOUND_EVENT.wrapAsHolder(h.value());
    }
}
