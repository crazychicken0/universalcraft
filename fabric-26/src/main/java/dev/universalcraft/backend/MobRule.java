package dev.universalcraft.backend;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;

/** 26.4's copy of the mobGriefing rule read. */
public final class MobRule {
    private MobRule() { }

    public static boolean mobGriefing(ServerLevel level) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }
}