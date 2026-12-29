package net.neoforged.fml.util;

import net.minecraftforge.fml.util.ObfuscationReflectionHelper.UnableToFindFieldException;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** NeoForge's access to private members by name. Only a member that has the same name here can be found. */
public final class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {
    }

    public static Method findMethod(Class<?> type, String name, Class<?>... parameters) {
        return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(type, name, parameters);
    }

    public static <T> Field findField(Class<? super T> type, String name) {
        return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(type, name);
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T getPrivateValue(Class<? super E> type, E instance, String name) {
        try {
            return (T) findField(type, name).get(instance);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read " + type.getName() + "." + name, e);
        } catch (UnableToFindFieldException e) {
            throw e;
        }
    }

    public static <T> void setPrivateValue(Class<? super T> type, T instance, Object value, String name) {
        net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(type, instance, value, name);
    }
}
