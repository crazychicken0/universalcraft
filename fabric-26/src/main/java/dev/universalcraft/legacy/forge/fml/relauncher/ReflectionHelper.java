package dev.universalcraft.legacy.forge.fml.relauncher;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Forge's private lookup. Only what the layer declares itself under the SRG name is found. */
public class ReflectionHelper {
    public static Method findMethod(Class<?> type, String name, String obfuscated, Class<?>... parameters) {
        for (String candidate : new String[] {obfuscated, name}) {
            try {
                Method method = type.getDeclaredMethod(candidate, parameters);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException tryNext) {
                // the other name
            }
        }
        throw new IllegalStateException("1.12.2 code reaches for " + type.getName() + "." + name + ", which the layer does not have");
    }

    public static Field findField(Class<?> type, String... names) {
        for (String candidate : names) {
            try {
                Field field = type.getDeclaredField(candidate);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException tryNext) {
                // the other name
            }
        }
        throw new IllegalStateException("1.12.2 code reaches into " + type.getName() + " for " + String.join("/", names) + ", which the layer does not have");
    }
}
