package dev.universalcraft.shim;

import net.minecraft.client.OptionInstance;

import java.lang.reflect.Field;
import java.util.function.Consumer;

/**
 * An option's listener was a {@code Consumer} field up to 1.21.x and is a {@code ValueUpdateListener} now. Mods that
 * replace it (through a mixin's shadow) keep handing in a consumer. The option is taken as an Object: in the mixin it is
 * typed as the mixin.
 */
public final class Breadth39Options {
    private Breadth39Options() { }

    private static Field listener() {
        try {
            Field f = OptionInstance.class.getDeclaredField("onValueUpdate");
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static Consumer<Object> getListener(Object option) {
        try {
            var now = (OptionInstance.ValueUpdateListener<Object>) listener().get(option);
            return now::valueChanged;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void setListener(Object option, Consumer<Object> consumer) {
        try {
            OptionInstance.ValueUpdateListener<Object> now = consumer::accept;
            listener().set(option, now);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
