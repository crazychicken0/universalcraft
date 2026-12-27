package dev.universalcraft.legacy.rt;

/** What java.lang.runtime.SwitchBootstraps gives pattern switches on Java 21, as plain static methods. */
public final class Switches {
    private Switches() { }

    /** The index of the first label from {@code restart} on that matches; -1 for null; labels.length if none. */
    public static int typeSwitch(Object target, int restart, Object[] labels) {
        if (target == null) return -1;
        for (int i = restart; i < labels.length; i++) {
            Object l = labels[i];
            if (l instanceof Class) {
                if (((Class<?>) l).isInstance(target)) return i;
            } else if (l instanceof Integer) {
                if (target instanceof Character && ((Character) target).charValue() == (Integer) l) return i;
                if ((target instanceof Integer || target instanceof Short || target instanceof Byte)
                        && ((Number) target).intValue() == (Integer) l) return i;
            } else if (l.equals(target)) {
                return i;
            }
        }
        return labels.length;
    }

    /** Labels are enum constant names or classes. */
    public static int enumSwitch(Enum<?> target, int restart, Object[] labels, Class<?> enumType) {
        if (target == null) return -1;
        for (int i = restart; i < labels.length; i++) {
            Object l = labels[i];
            if (l instanceof String ? target.name().equals(l) : ((Class<?>) l).isInstance(target)) return i;
        }
        return labels.length;
    }
}
