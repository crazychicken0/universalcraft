package dev.universalcraft.legacy.forge.registries;

import net.minecraft.sounds.SoundEvent;

public final class SoundEntry extends IForgeRegistryEntry.Impl<SoundEntry> {
    public final SoundEvent sound;

    public SoundEntry(SoundEvent sound, String name) {
        this.sound = sound;
        setRegistryName(name);
    }
}
