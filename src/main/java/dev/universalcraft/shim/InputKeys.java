package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

/**
 * The numbers old mods use for keys, mouse buttons and modifiers, and the game's input events, for the input rules.
 * Old code always sees GLFW's numbers: key tokens, buttons 0 = left, 1 = right, 2 = middle, and modifier bits
 * 1 shift, 2 control, 4 alt, 8 super, 16 caps lock, 32 num lock. On 1.21.10 the game uses the same numbers, so this
 * class only takes events apart and puts them together. fabric-26 has its own version, where the game uses SDL's.
 */
public final class InputKeys {
    private InputKeys() {}

    // ---- key events ----

    public static int key(KeyEvent e) {
        return e.key();
    }

    public static int scancode(KeyEvent e) {
        return e.scancode();
    }

    public static int mods(KeyEvent e) {
        return e.modifiers();
    }

    public static KeyEvent keyEvent(int key, int scancode, int mods) {
        return new KeyEvent(key, scancode, mods);
    }

    /** Whether {@code e} is the event an old method received as these numbers. */
    public static boolean keyIs(KeyEvent e, int key, int scancode) {
        return e.key() == key && e.scancode() == scancode;
    }

    // ---- characters ----

    public static int codepoint(CharacterEvent e) {
        return e.codepoint();
    }

    public static int charMods(CharacterEvent e) {
        return e.modifiers();
    }

    public static CharacterEvent charEvent(int codepoint, int mods) {
        return new CharacterEvent(codepoint, mods);
    }

    // ---- mouse buttons ----

    public static int button(MouseButtonInfo info) {
        return info.button();
    }

    public static int buttonMods(MouseButtonInfo info) {
        return info.modifiers();
    }

    public static MouseButtonInfo buttonInfo(int button, int mods) {
        return new MouseButtonInfo(button, mods);
    }

    /** For overrides of {@code checkHotbarMouseClicked(int)} and {@code matchesMouse(int)}. */
    public static int mouseButton(MouseButtonEvent e) {
        return button(e.buttonInfo());
    }

    // ---- keyboard state ----

    private static Window window() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.getWindow();
    }

    /** The modifiers held now, for events an old mod makes up without having received one. */
    public static int currentMods() {
        Window w = window();
        if (w == null) return 0;
        int mods = 0;
        if (InputConstants.isKeyDown(w, InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(w, InputConstants.KEY_RSHIFT)) mods |= 1;
        if (InputConstants.isKeyDown(w, InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(w, InputConstants.KEY_RCONTROL)) mods |= 2;
        if (InputConstants.isKeyDown(w, InputConstants.KEY_LALT) || InputConstants.isKeyDown(w, InputConstants.KEY_RALT)) mods |= 4;
        if (InputConstants.isKeyDown(w, InputConstants.KEY_LSUPER) || InputConstants.isKeyDown(w, InputConstants.KEY_RSUPER)) mods |= 8;
        return mods;
    }

    /** Replaces {@code InputConstants.isKeyDown(long, int)}; the game has one window, whose handle old mods pass. */
    public static boolean isKeyDown(long handle, int key) {
        Window w = window();
        return w != null && InputConstants.isKeyDown(w, key);
    }

    /** Replaces {@code InputConstants.getKey(int, int)}. */
    public static InputConstants.Key getKey(int key, int scancode) {
        return InputConstants.getKey(new KeyEvent(key, scancode, 0));
    }

    /** A key number an old mod gives a KeyMapping of this type. */
    public static int bindingKey(InputConstants.Type type, int value) {
        return value;
    }

    /** Replaces {@code InputConstants.grabOrReleaseMouse(long, int, double, double)}. */
    public static void grabOrRelease(long handle, int mode, double x, double y) {
        Window w = window();
        if (w != null) InputConstants.grabOrReleaseMouse(w, mode, x, y);
    }

    /** For mixins into {@code setup(long)}, which now takes the window. */
    public static long handle(Window w) {
        return w.handle();
    }

    // ---- what KeyboardHandler.keyPress, charTyped and MouseHandler.onPress used to receive, for mixins into them ----

    public static int pressKey(long handle, int action, KeyEvent e) {
        return key(e);
    }

    public static int pressScancode(long handle, int action, KeyEvent e) {
        return scancode(e);
    }

    public static int pressAction(long handle, int action, KeyEvent e) {
        return action;
    }

    public static int pressMods(long handle, int action, KeyEvent e) {
        return mods(e);
    }

    public static int typedChar(long handle, CharacterEvent e) {
        return codepoint(e);
    }

    public static int typedMods(long handle, CharacterEvent e) {
        return charMods(e);
    }

    public static int pressButton(long handle, MouseButtonInfo info, int action) {
        return button(info);
    }

    public static int pressButtonMods(long handle, MouseButtonInfo info, int action) {
        return buttonMods(info);
    }
}
