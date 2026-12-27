package dev.universalcraft.legacy.rt;

import java.lang.invoke.MethodHandle;
import java.util.Objects;

/**
 * What java.lang.runtime.ObjectMethods gives records on Java 16+, for records turned into Java 8 classes.
 * Components are compared as their boxed values: Float.equals and Double.equals compare bit patterns, as
 * ObjectMethods does through Float.compare and Double.compare.
 */
public final class Records {
    private Records() { }

    public static String toString(Object self, Class<?> type, String names, MethodHandle[] getters) {
        StringBuilder b = new StringBuilder(type.getSimpleName()).append('[');
        String[] n = names.isEmpty() ? new String[0] : names.split(";");
        for (int i = 0; i < getters.length; i++) {
            if (i > 0) b.append(", ");
            b.append(n[i]).append('=').append(get(getters[i], self));
        }
        return b.append(']').toString();
    }

    public static int hashCode(Object self, Class<?> type, String names, MethodHandle[] getters) {
        int h = 0;
        for (MethodHandle g : getters) h = 31 * h + Objects.hashCode(get(g, self));
        return h;
    }

    public static boolean equals(Object self, Object other, Class<?> type, String names, MethodHandle[] getters) {
        if (self == other) return true;
        if (other == null || other.getClass() != type) return false;
        for (MethodHandle g : getters) if (!Objects.equals(get(g, self), get(g, other))) return false;
        return true;
    }

    private static Object get(MethodHandle g, Object o) {
        try {
            return g.invoke(o);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
