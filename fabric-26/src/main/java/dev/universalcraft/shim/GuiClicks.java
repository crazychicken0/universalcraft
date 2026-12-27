package dev.universalcraft.shim;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;

/**
 * Screen.handleComponentClicked(Style) until 1.21.11 (gui3-26.rules): with shift held it inserted the style's
 * insertion text; else it ran the style's click event as the game runs them, and answered whether there was one.
 * 26.4 has no such method on Screen; it runs click events through Screen.defaultHandleGameClickEvent, used here.
 * <p>An old mod's screen that overrode the method still has it, now only its own: a call made through Screen (or a
 * super call) reaches this shim, which runs the screen's own method when it has one, so the override still decides.
 * Its super call comes back here while it runs and gets the default behaviour.
 */
public final class GuiClicks {
    private GuiClicks() {}

    private static final ThreadLocal<Screen> inOverride = new ThreadLocal<>();

    public static boolean handleComponentClicked(Screen screen, Style style) {
        Method own = inOverride.get() == screen ? null : override(screen.getClass());
        if (own != null) {
            Screen outer = inOverride.get();
            inOverride.set(screen);
            try {
                return (Boolean) own.invoke(screen, style);
            } catch (InvocationTargetException e) {
                throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            } finally {
                inOverride.set(outer);
            }
        }
        return byDefault(screen, style);
    }

    /** What Screen.handleComponentClicked did. */
    static boolean byDefault(Screen screen, Style style) {
        if (style == null) return false;
        Minecraft mc = Minecraft.getInstance();
        ClickEvent event = style.getClickEvent();
        if (mc.hasShiftDown()) {
            if (style.getInsertion() != null) invoke(INSERT, screen, style.getInsertion(), false);
            return false;
        }
        if (event == null) return false;
        invoke(DEFAULT_EVENT, null, event, mc, screen);
        return true;
    }

    /** A method handleComponentClicked(Style)Z an old mod's screen declares (the game's own classes have none). */
    static Method override(Class<?> c) {
        for (; c != null && c != Screen.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraft.")) continue;
            try {
                Method m = c.getDeclaredMethod("handleComponentClicked", Style.class);
                if (m.getReturnType() == boolean.class) {
                    m.setAccessible(true);
                    return m;
                }
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    private static final Method INSERT = find("insertText", String.class, boolean.class);
    private static final Method DEFAULT_EVENT = find("defaultHandleGameClickEvent", ClickEvent.class, Minecraft.class, Screen.class);

    private static Method find(String name, Class<?>... args) {
        try {
            Method m = Screen.class.getDeclaredMethod(name, args);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void invoke(Method m, Object on, Object... args) {
        try {
            m.invoke(on, args);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
