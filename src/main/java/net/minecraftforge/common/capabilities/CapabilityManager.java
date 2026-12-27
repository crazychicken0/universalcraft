package net.minecraftforge.common.capabilities;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hands out the one capability per type name. {@code injectCapabilities}, which Forge uses to scan mod files, is
 * not offered: the layer has no scan data, and mods do not call it.
 */
public enum CapabilityManager {
    INSTANCE;

    private final Map<String, Capability<?>> byName = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T> Capability<T> get(CapabilityToken<T> type) {
        return (Capability<T>) INSTANCE.byName.computeIfAbsent(type.getType(), Capability::new);
    }

    static String typeName(Type t) {
        if (t instanceof ParameterizedType p) t = p.getRawType();
        if (t instanceof Class<?> c) return c.getName();
        throw new IllegalArgumentException("Capability type must be a class or interface: " + t);
    }

    void register(Class<?> type) {
        byName.computeIfAbsent(type.getName(), Capability::new).markRegistered();
    }
}
