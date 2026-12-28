package net.minecraftforge.fml.util;

import java.lang.reflect.Field;

/**
 * Forge's access to private fields by their 1.20.1 names. Only a field that has the same name here can be found; any
 * other is left alone and said so (item properties, for one, are components now).
 */
public final class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {
    }

    /** A method by its name (translated with the mod, like any other string naming a member) and parameter types. */
    public static java.lang.reflect.Method findMethod(Class<?> type, String name, Class<?>... parameters) {
        try {
            java.lang.reflect.Method method = type.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new UnableToFindMethodException(type.getName() + "." + name, e);
        }
    }

    public static <T> Field findField(Class<? super T> type, String name) {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new UnableToFindFieldException(type.getName() + "." + name, e);
        }
    }

    public static class UnableToFindMethodException extends RuntimeException {
        UnableToFindMethodException(String what, Throwable cause) {
            super("There is no method " + what + " here", cause);
        }
    }

    public static class UnableToFindFieldException extends RuntimeException {
        UnableToFindFieldException(String what, Throwable cause) {
            super("There is no field " + what + " here", cause);
        }
    }

    public static <T> void setPrivateValue(Class<? super T> type, T instance, Object value, String name) {
        // Item.maxStackSize (f_41370_ to 1.20.1, field_8013 as Fabric names it): a component now, which the stack size mixin lets a mod change.
        if (type == net.minecraft.world.item.Item.class && instance instanceof net.minecraft.world.item.Item item
                && value instanceof Integer size && (name.equals("f_41370_") || name.equals("field_8013") || name.equals("maxStackSize"))) {
            dev.universalcraft.shim.OldItemFields.setStackSize(item, size);
            return;
        }
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            field.set(instance, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("A mod's change of {}.{} is not made: there is no such field here",
                    type.getSimpleName(), name);
        }
    }
}