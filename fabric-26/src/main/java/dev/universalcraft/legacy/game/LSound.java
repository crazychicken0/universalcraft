package dev.universalcraft.legacy.game;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class LSound {
    public static SoundEvent vanilla(String id) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(id));
    }

    public static SoundEvent create(Identifier id) {
        return SoundEvent.createVariableRangeEvent(id);
    }

    /** A sound is the game's own record; the name a mod registers it under is kept beside it. */
    private static final java.util.Map<SoundEvent, Identifier> NAMES = new java.util.IdentityHashMap<>();

    public static SoundEvent setRegistryName(SoundEvent sound, String name) {
        String full = name.indexOf(':') >= 0 ? name : dev.universalcraft.legacy.Legacy.currentMod() + ":" + name;
        return setRegistryName(sound, Identifier.parse(full.toLowerCase(java.util.Locale.ROOT)));
    }

    public static SoundEvent setRegistryName(SoundEvent sound, Identifier name) {
        NAMES.put(sound, name);
        return sound;
    }

    public static Identifier getRegistryName(SoundEvent sound) {
        Identifier named = NAMES.get(sound);
        return named != null ? named : sound.location();
    }
}
