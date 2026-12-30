package dev.universalcraft.legacy.game;

import net.minecraft.server.PlayerAdvancements;

/** 1.12.2 PlayerAdvancements shim: 1.12.2 advancements are not loaded, so granting is a safe no-op. */
public final class LPlayerAdvancements {
    private LPlayerAdvancements() { }

    public static boolean func_192147_a(PlayerAdvancements advancements, Object advancement, String criterion) {
        return false;
    }
}
