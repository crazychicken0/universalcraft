package dev.universalcraft.legacy;

public class ItemFood extends Item {
    public final int heal;
    public final float saturation;

    public ItemFood(int heal, float saturation, boolean wolves) {
        this.heal = heal;
        this.saturation = saturation;
    }

    public ItemFood(int heal, boolean wolves) {
        this(heal, 0.6F, wolves);
    }
}
