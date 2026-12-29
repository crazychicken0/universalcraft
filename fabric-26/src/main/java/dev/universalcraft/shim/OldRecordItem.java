package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * RecordItem, which 1.21 replaced by a data component naming a song from a data pack. The item itself works; a jukebox
 * does not play it, which is said once.
 */
public class OldRecordItem extends Item {
    private static boolean told;
    private final int analogOutput;
    private final Supplier<SoundEvent> sound;
    private final int lengthInTicks;

    public OldRecordItem(int analogOutput, Supplier<SoundEvent> sound, Item.Properties properties, int lengthInTicks) {
        super(properties);
        this.analogOutput = analogOutput;
        this.sound = sound;
        this.lengthInTicks = lengthInTicks;
        if (!told) {
            told = true;
            LoggerFactory.getLogger("UniversalCraft").warn("Music discs of mods made before 1.21 are items only: a jukebox does not play them");
        }
    }

    public OldRecordItem(int analogOutput, SoundEvent sound, Item.Properties properties, int lengthInTicks) {
        this(analogOutput, () -> sound, properties, lengthInTicks);
    }

    public int getAnalogOutput() {
        return analogOutput;
    }

    public SoundEvent getSound() {
        return sound.get();
    }

    public int getLengthInTicks() {
        return lengthInTicks;
    }
}