package dev.universalcraft.legacy;

/** Minecraft 1.12.2 DimensionType enum backed by stable IDs. */
public enum DimensionType {
    OVERWORLD(0, "overworld", ""),
    NETHER(-1, "the_nether", "_nether"),
    THE_END(1, "the_end", "_end");

    private final int id;
    private final String name;
    private final String suffix;

    DimensionType(int id, String name, String suffix) {
        this.id = id;
        this.name = name;
        this.suffix = suffix;
    }

    public int func_186068_a() {
        return id;
    }

    public String func_186065_b() {
        return name;
    }

    public String func_186067_c() {
        return suffix;
    }

    public static DimensionType func_186069_a(int id) {
        for (DimensionType type : values()) {
            if (type.id == id) return type;
        }
        return OVERWORLD;
    }
}
