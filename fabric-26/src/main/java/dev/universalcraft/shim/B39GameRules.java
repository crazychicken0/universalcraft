package dev.universalcraft.shim;

import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRules;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * 26.4: a mod's own game rules. Old mods describe a rule by a GameRules.Type made by BooleanValue.create or
 * IntegerValue.create and pass it to GameRules.register (class and call rules in breadth39-26.rules). Rule names are
 * identifiers now, so a camelCase name is registered in snake_case: /gamerule my_rule. Rules with a change listener
 * have no counterpart and stay reported.
 */
public final class B39GameRules {
    private B39GameRules() { }

    /** The old GameRules.Type: the value's kind and default. */
    public static final class Type {
        final Object fallback;

        Type(Object fallback) {
            this.fallback = fallback;
        }
    }

    /** Stands for the old GameRules.BooleanValue. */
    public static final class BooleanValue {
        private BooleanValue() { }

        public static Type create(boolean fallback) {
            return new Type(fallback);
        }
    }

    /** Stands for the old GameRules.IntegerValue. */
    public static final class IntegerValue {
        private IntegerValue() { }

        public static Type create(int fallback) {
            return new Type(fallback);
        }
    }

    public static GameRule<?> register(String name, GameRuleCategory category, Type type) {
        String id = name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./:-]", "_");
        try {
            if (type.fallback instanceof Boolean on) {
                return (GameRule<?>) method("registerBoolean", boolean.class).invoke(null, id, category, on);
            }
            // The old integer rules take any value.
            Method integer = method("registerInteger", int.class, int.class);
            return (GameRule<?>) integer.invoke(null, id, category, type.fallback, Integer.MIN_VALUE);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Game rule " + name + " could not be registered", e);
        }
    }

    private static Method method(String name, Class<?>... values) throws NoSuchMethodException {
        Class<?>[] all = new Class<?>[values.length + 2];
        all[0] = String.class;
        all[1] = GameRuleCategory.class;
        System.arraycopy(values, 0, all, 2, values.length);
        Method method = GameRules.class.getDeclaredMethod(name, all);
        method.setAccessible(true);
        return method;
    }
}
