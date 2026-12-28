package dev.universalcraft.legacy.game;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public final class LBox {
    public static AABB func_186662_g(AABB box, double by) {
        return box.inflate(by);
    }

    public static AABB func_186670_a(AABB box, BlockPos by) {
        return box.move(by);
    }
}
