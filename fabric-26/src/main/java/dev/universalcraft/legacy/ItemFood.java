package dev.universalcraft.legacy;

public class ItemFood extends Item {
    public ItemFood func_185070_a(PotionEffect effect, float chance) {
        Legacy.unsupported("what eating a mod's food does besides filling");
        return this;
    }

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
