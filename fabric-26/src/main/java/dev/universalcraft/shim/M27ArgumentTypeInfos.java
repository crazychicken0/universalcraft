package dev.universalcraft.shim;

import com.mojang.brigadier.arguments.ArgumentType;

import java.util.HashMap;
import java.util.Map;

/**
 * mantle27 (26.4): the old ArgumentTypeInfos (class rule in mantle27-26.rules). Forge's registerByClass tells the game
 * which info serializes a raw argument class; as in Forge the class must match exactly.
 */
public final class M27ArgumentTypeInfos {
    private static final Map<Class<?>, M27ArgumentTypeInfo<?, ?>> BY_CLASS = new HashMap<>();

    private M27ArgumentTypeInfos() { }

    public static synchronized <A extends ArgumentType<?>, T extends M27ArgumentTypeInfo.Template<A>, I extends M27ArgumentTypeInfo<A, T>> I registerByClass(Class<A> infoClass, I info) {
        BY_CLASS.put(infoClass, info);
        return info;
    }

    public static synchronized boolean isClassRecognized(Class<?> clazz) {
        return BY_CLASS.containsKey(clazz);
    }

    /** The info registered for this argument's class, or null. */
    public static synchronized M27ArgumentTypeInfo<?, ?> infoFor(ArgumentType<?> argument) {
        return BY_CLASS.get(argument.getClass());
    }

    /** The old ArgumentTypeInfos.byClass: throws for a class nobody registered, as the old game did. */
    public static M27ArgumentTypeInfo<?, ?> byClass(ArgumentType<?> argument) {
        M27ArgumentTypeInfo<?, ?> info = infoFor(argument);
        if (info == null) throw new IllegalArgumentException("Unrecognized argument type " + argument + " (" + argument.getClass() + ")");
        return info;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <A extends ArgumentType<?>> M27ArgumentTypeInfo.Template<A> unpack(A argument) {
        return (M27ArgumentTypeInfo.Template<A>) ((M27ArgumentTypeInfo) byClass(argument)).unpack(argument);
    }
}
