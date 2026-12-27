package dev.universalcraft.shim;

/** FogShape of 1.20.1, gone since 1.21.6: how fog was measured. Mods read it from their data files by its names. */
public enum S34FogShape {
    SPHERE(0),
    CYLINDER(1);

    private final int index;

    S34FogShape(int index) {
        this.index = index;
    }

    public int getIndex() {
        return index;
    }
}
