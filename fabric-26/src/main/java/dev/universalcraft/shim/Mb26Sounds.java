package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;

import java.util.Optional;

/**
 * members26: SoundEvents fields that changed shape in 26.x (field rules in members26-26.rules).
 * <ul>
 * <li>A block's five sounds (AMETHYST_BLOCK_BREAK ... _FALL) are one BlockSoundCollection field (AMETHYST_BLOCK) of
 * optional holders. A field 1.21.10 had is always present in its collection (the collections that leave sounds out
 * mask exactly the ones 1.21.10 did not have), so the old field reads the registered event.</li>
 * <li>Fields that held a Holder.Reference hold a Holder: the holder is the registry's reference.</li>
 * <li>Fields that held a SoundEvent hold a Holder: its value.</li>
 * </ul>
 */
public final class Mb26Sounds {
    private Mb26Sounds() {
    }

    public static SoundEvent breakSound(BlockSoundCollection<Optional<Holder<SoundEvent>>> c) {
        return event(c.breakSound(), "break");
    }

    public static SoundEvent stepSound(BlockSoundCollection<Optional<Holder<SoundEvent>>> c) {
        return event(c.stepSound(), "step");
    }

    public static SoundEvent placeSound(BlockSoundCollection<Optional<Holder<SoundEvent>>> c) {
        return event(c.placeSound(), "place");
    }

    public static SoundEvent hitSound(BlockSoundCollection<Optional<Holder<SoundEvent>>> c) {
        return event(c.hitSound(), "hit");
    }

    public static SoundEvent fallSound(BlockSoundCollection<Optional<Holder<SoundEvent>>> c) {
        return event(c.fallSound(), "fall");
    }

    private static SoundEvent event(Optional<Holder<SoundEvent>> sound, String slot) {
        return sound.orElseThrow(() -> new IllegalStateException("this block sound collection has no " + slot + " sound")).value();
    }

    /** A Holder field that was a Holder.Reference: the registry's reference for it. */
    public static Holder.Reference<SoundEvent> reference(Holder<SoundEvent> sound) {
        if (sound instanceof Holder.Reference<SoundEvent> r) return r;
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.value()) instanceof Holder.Reference<SoundEvent> r ? r
                : BuiltInRegistries.SOUND_EVENT.getOrThrow(sound.unwrapKey().orElseThrow());
    }

    /** A Holder field that was a SoundEvent: the sound itself. */
    public static SoundEvent value(Holder<SoundEvent> sound) {
        return sound.value();
    }
}
