package dev.universalcraft.shim;

import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Test signature for the 26.4-only shim, which is not on the main test classpath. */
public final class Fluids26 {
    private Fluids26() { }

    public static BooleanProperty falling() {
        return null;
    }
}
