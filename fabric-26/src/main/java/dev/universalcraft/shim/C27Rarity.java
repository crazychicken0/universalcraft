package dev.universalcraft.shim;

/** Enchantment.Rarity of 1.20.1, gone since 1.20.5; the field names are the ones mods refer to. */
public final class C27Rarity {
    public static final C27Rarity COMMON = new C27Rarity(10);
    public static final C27Rarity UNCOMMON = new C27Rarity(5);
    public static final C27Rarity RARE = new C27Rarity(2);
    public static final C27Rarity VERY_RARE = new C27Rarity(1);

    private final int weight;

    private C27Rarity(int weight) {
        this.weight = weight;
    }

    /** getWeight */
    public int getWeight() {
        return weight;
    }
}