package dev.universalcraft.legacy.game;

import net.minecraft.world.InteractionResult;

public final class LResult {
    public static InteractionResult SUCCESS() {
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult PASS() {
        return InteractionResult.PASS;
    }

    public static InteractionResult FAIL() {
        return InteractionResult.FAIL;
    }
}
