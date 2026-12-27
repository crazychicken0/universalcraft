package dev.universalcraft.shim;

import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * 26.4: a game rule's key (old GameRules.Key) is the rule itself, GameRule (class rule in tinkers12-26.rules), and its
 * value is read with get. getBoolean and getInt read a boolean or an int rule's value, as before.
 */
public final class T12GameRules {
    private T12GameRules() { }

    @SuppressWarnings("unchecked")
    public static boolean getBoolean(GameRules rules, GameRule<?> rule) {
        Object value = rules.get((GameRule<Object>) rule);
        // doFireTick became a radius: no fire spreads around a player when it is 0.
        return value instanceof Integer number ? number != 0 : (Boolean) value;
    }

    @SuppressWarnings("unchecked")
    public static int getInt(GameRules rules, GameRule<?> rule) {
        return rules.get((GameRule<Integer>) rule);
    }
}
