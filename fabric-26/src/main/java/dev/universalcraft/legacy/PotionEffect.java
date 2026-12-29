package dev.universalcraft.legacy;

public class PotionEffect {
    public final Potion potion;
    public final int duration, amplifier;

    public PotionEffect(Potion potion, int duration) {
        this(potion, duration, 0);
    }

    public PotionEffect(Potion potion, int duration, int amplifier) {
        this.potion = potion;
        this.duration = duration;
        this.amplifier = amplifier;
    }
}
