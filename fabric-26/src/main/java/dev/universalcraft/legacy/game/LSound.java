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

    /** The registry name 1.12.2 set after construction is the id it was constructed with. */
    public static dev.universalcraft.legacy.forge.registries.IForgeRegistryEntry<?> setRegistryName(SoundEvent sound, String name) {
        return new dev.universalcraft.legacy.forge.registries.SoundEntry(sound, name);
    }
}
