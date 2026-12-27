package dev.universalcraft.backend;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/** The mobGriefing rule of a level; 26.4 has its own copy of this class, its game rules being another system. */
public final class MobRule {
    private MobRule() { }

    public static boolean mobGriefing(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }
}