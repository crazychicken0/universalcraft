package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * tinkers16 (26.4): the cat, chicken, cow and pig sounds of SoundEvents, which 26.1 moved into per-variant sound sets
 * (CAT_SOUNDS...). The classic sets register the old ids, so each old field is the sound event registered under its
 * old id; a missing one is an error, not a silent stand-in.
 */
public final class T16Sounds {
    private T16Sounds() { }

    private static SoundEvent sound(String id) {
        SoundEvent s = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(id));
        if (s == null) throw new IllegalStateException("no sound event minecraft:" + id + " in this game");
        return s;
    }

    public static SoundEvent catAmbient() { return sound("entity.cat.ambient"); }
    public static SoundEvent catBegForFood() { return sound("entity.cat.beg_for_food"); }
    public static SoundEvent catDeath() { return sound("entity.cat.death"); }
    public static SoundEvent catEat() { return sound("entity.cat.eat"); }
    public static SoundEvent catHiss() { return sound("entity.cat.hiss"); }
    public static SoundEvent catHurt() { return sound("entity.cat.hurt"); }
    public static SoundEvent catPurr() { return sound("entity.cat.purr"); }
    public static SoundEvent catPurreow() { return sound("entity.cat.purreow"); }
    public static SoundEvent catStrayAmbient() { return sound("entity.cat.stray_ambient"); }
    public static SoundEvent chickenAmbient() { return sound("entity.chicken.ambient"); }
    public static SoundEvent chickenDeath() { return sound("entity.chicken.death"); }
    public static SoundEvent chickenHurt() { return sound("entity.chicken.hurt"); }
    public static SoundEvent chickenStep() { return sound("entity.chicken.step"); }
    public static SoundEvent cowAmbient() { return sound("entity.cow.ambient"); }
    public static SoundEvent cowDeath() { return sound("entity.cow.death"); }
    public static SoundEvent cowHurt() { return sound("entity.cow.hurt"); }
    public static SoundEvent cowStep() { return sound("entity.cow.step"); }
    public static SoundEvent pigAmbient() { return sound("entity.pig.ambient"); }
    public static SoundEvent pigDeath() { return sound("entity.pig.death"); }
    public static SoundEvent pigHurt() { return sound("entity.pig.hurt"); }
}