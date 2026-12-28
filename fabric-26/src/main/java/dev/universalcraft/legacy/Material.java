package dev.universalcraft.legacy;

public class Material {
    public static final Material field_151579_a = new Material(true);
    public static final Material field_151575_d = new Material(false);
    public static final Material field_151576_e = new Material(false);
    public static final Material field_151573_f = new Material(false);
    public static final Material field_151574_g = new Material(false);
    public static final Material field_151571_B = new Material(false);
    public static final Material field_151580_n = new Material(false);
    public static final Material field_151584_j = new Material(false);
    public static final Material field_151592_s = new Material(false);
    public static final Material field_151586_h = new Material(true);

    public final boolean replaceable;
    final MapColor color = new MapColor();

    public Material(boolean replaceable) {
        this.replaceable = replaceable;
    }

    public MapColor func_151565_r() {
        return color;
    }
}
