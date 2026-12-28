package dev.universalcraft.legacy.game;

import net.minecraft.core.Direction;

public final class LDirection {
    public static int func_176736_b(Direction d) {
        return d.get2DDataValue();
    }

    public static int func_176745_a(Direction d) {
        return d.get3DDataValue();
    }

    public static int func_82601_c(Direction d) {
        return d.getStepX();
    }

    public static int func_82599_e(Direction d) {
        return d.getStepZ();
    }

    public static Direction.Axis func_176740_k(Direction d) {
        return d.getAxis();
    }

    public static Direction func_176734_d(Direction d) {
        return d.getOpposite();
    }

    public static Direction func_176735_f(Direction d) {
        return d.getCounterClockWise();
    }

    public static Direction func_176746_e(Direction d) {
        return d.getClockWise();
    }

    public static Direction func_176733_a(double angle) {
        return Direction.fromYRot(angle);
    }

    public static Direction func_176731_b(int horizontal) {
        return Direction.from2DDataValue(horizontal);
    }

    public static Direction func_82600_a(int index) {
        return Direction.from3DDataValue(index);
    }
}
