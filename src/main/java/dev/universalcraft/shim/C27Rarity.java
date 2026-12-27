package dev.universalcraft.shim;

/** Enchantment.Rarity of 1.20.1, gone since 1.20.5; the field names are the ones mods refer to. */
public final class C27Rarity {
    public static final C27Rarity field_9087 = new C27Rarity(10);
    public static final C27Rarity field_9090 = new C27Rarity(5);
    public static final C27Rarity field_9088 = new C27Rarity(2);
    public static final C27Rarity field_9091 = new C27Rarity(1);

    private final int field_9089;

    private C27Rarity(int weight) {
        this.field_9089 = weight;
    }

    /** getWeight */
    public int method_8186() {
        return field_9089;
    }
}