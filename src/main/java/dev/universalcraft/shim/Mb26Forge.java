package dev.universalcraft.shim;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * members26: Forge's per-stack and per-state methods (ItemStack.canEquip, BlockState.canHarvestBlock...) ask the item or
 * block (IForgeItem / IForgeBlock), whose default the shims give. An old mod's item or block that overrides such a hook
 * keeps the Forge name for it, as the game has no method of that name to rename it to; it is found and asked here.
 */
public final class Mb26Forge {
    private static final Map<String, ClassValue<Method>> HOOKS = new ConcurrentHashMap<>();

    private Mb26Forge() { }

    /** The override of hook {@code name(params)} in {@code type} or a superclass below {@code base}, or null. */
    public static Method hook(Class<?> base, Class<?> type, String name, Class<?>[] params) {
        ClassValue<Method> v = HOOKS.computeIfAbsent(base.getName() + '.' + name + Arrays.toString(params), k -> new ClassValue<>() {
            @Override
            protected Method computeValue(Class<?> c) {
                for (Class<?> at = c; at != null && at != base && at != Object.class; at = at.getSuperclass()) {
                    try {
                        Method m = at.getDeclaredMethod(name, params);
                        if (Modifier.isStatic(m.getModifiers())) return null;
                        m.setAccessible(true);
                        return m;
                    } catch (NoSuchMethodException e) {
                        // look further up
                    }
                }
                return null;
            }
        });
        return v.get(type);
    }

    public static Object call(Method m, Object self, Object[] args) {
        try {
            return m.invoke(self, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
