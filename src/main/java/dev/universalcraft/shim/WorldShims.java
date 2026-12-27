package dev.universalcraft.shim;

import net.minecraft.world.level.Level;

public final class WorldShims {
    public static boolean isClientSide(Level level) {
        return level.isClientSide();
    }
}
