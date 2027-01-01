package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.universalcraft.gui.ForgeKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraftforge.client.settings.IKeyConflictContext;
import org.lwjgl.sdl.SDLKeyboard;

/**
 * The 26.4 version: the game moved from GLFW to SDL3, so keys are SDL scancodes, mouse buttons count from 1 (left,
 * middle, right) and modifiers have SDL's bits, while old mods keep comparing with GLFW's numbers. Everything an old
 * method receives is turned into GLFW's numbers here, and everything it passes on back into SDL's. An old scancode
 * stands for the SDL scancode, so it survives the round trip.
 */
public final class InputKeys {
    private InputKeys() {}

    /** GLFW key token, SDL scancode: the game's KEY_ constants of 1.21.10 and 26.4 paired by name, and a few GLFW keys it has no constant for. */
    private static final int[] PAIRS = {
        32, 44, 39, 52, 44, 54, 45, 45, 46, 55, 47, 56, 48, 39, 49, 30, 50, 31, 51, 32, 52, 33, 53, 34, 54, 35, 55, 36, 56, 37,
        57, 38, 59, 51, 61, 46, 65, 4, 66, 5, 67, 6, 68, 7, 69, 8, 70, 9, 71, 10, 72, 11, 73, 12, 74, 13, 75, 14, 76, 15, 77, 16,
        78, 17, 79, 18, 80, 19, 81, 20, 82, 21, 83, 22, 84, 23, 85, 24, 86, 25, 87, 26, 88, 27, 89, 28, 90, 29, 91, 47, 92, 49,
        93, 48, 96, 53, 256, 41, 257, 40, 258, 43, 259, 42, 260, 73, 261, 76, 262, 79, 263, 80, 264, 81, 265, 82, 266, 75,
        267, 78, 268, 74, 269, 77, 280, 57, 281, 71, 282, 83, 283, 70, 284, 72, 290, 58, 291, 59, 292, 60, 293, 61, 294, 62,
        295, 63, 296, 64, 297, 65, 298, 66, 299, 67, 300, 68, 301, 69, 302, 104, 303, 105, 304, 106, 305, 107, 306, 108,
        307, 109, 308, 110, 309, 111, 310, 112, 311, 113, 312, 114, 313, 115, 320, 98, 321, 89, 322, 90, 323, 91, 324, 92,
        325, 93, 326, 94, 327, 95, 328, 96, 329, 97, 330, 220, 332, 85, 334, 87, 335, 88, 336, 103, 340, 225, 341, 224,
        342, 226, 344, 229, 345, 228, 346, 230,
        // LSUPER/RSUPER are LGUI/RGUI in 26.4; KP_DIVIDE, KP_SUBTRACT, MENU and WORLD_1 have no constant of the game.
        343, 227, 347, 231, 331, 84, 333, 86, 348, 101, 161, 100,
    };
    private static final int[] TO_SDL = new int[349], TO_GLFW = new int[512];

    static {
        java.util.Arrays.fill(TO_SDL, -1);
        java.util.Arrays.fill(TO_GLFW, -1);
        for (int i = 0; i < PAIRS.length; i += 2) {
            TO_SDL[PAIRS[i]] = PAIRS[i + 1];
            TO_GLFW[PAIRS[i + 1]] = PAIRS[i];
        }
    }

    /** SDL's 0 for keys without one, as GLFW's -1 was. */
    public static int sdlScancode(int glfwKey) {
        return glfwKey >= 0 && glfwKey < TO_SDL.length && TO_SDL[glfwKey] >= 0 ? TO_SDL[glfwKey] : 0;
    }

    /** As GLFW did, a key it has no token for is -1, known only by its scancode. */
    public static int glfwKey(int sdlScancode) {
        return sdlScancode >= 0 && sdlScancode < TO_GLFW.length && TO_GLFW[sdlScancode] >= 0 ? TO_GLFW[sdlScancode] : -1;
    }

    public static int glfwMods(int sdl) {
        int m = 0;
        if ((sdl & 0x0003) != 0) m |= 1;
        if ((sdl & 0x00C0) != 0) m |= 2;
        if ((sdl & 0x0300) != 0) m |= 4;
        if ((sdl & 0x0C00) != 0) m |= 8;
        if ((sdl & 0x2000) != 0) m |= 16;
        if ((sdl & 0x1000) != 0) m |= 32;
        return m;
    }

    /** A pressed side is not known from GLFW's bits; the left one stands for both. */
    public static int sdlMods(int glfw) {
        int m = 0;
        if ((glfw & 1) != 0) m |= 0x0001;
        if ((glfw & 2) != 0) m |= 0x0040;
        if ((glfw & 4) != 0) m |= 0x0100;
        if ((glfw & 8) != 0) m |= 0x0400;
        if ((glfw & 16) != 0) m |= 0x2000;
        if ((glfw & 32) != 0) m |= 0x1000;
        return m;
    }

    /** GLFW: 0 left, 1 right, 2 middle, then 3, 4... SDL: 1 left, 2 middle, 3 right, then 4, 5... */
    public static int sdlButton(int glfw) {
        return glfw == 0 ? 1 : glfw == 1 ? 3 : glfw == 2 ? 2 : glfw + 1;
    }

    public static int glfwButton(int sdl) {
        return sdl == 1 ? 0 : sdl == 3 ? 1 : sdl == 2 ? 2 : sdl - 1;
    }

    // ---- key events ----

    public static int key(KeyEvent e) {
        return glfwKey(e.key());
    }

    public static int scancode(KeyEvent e) {
        return e.key();
    }

    public static int mods(KeyEvent e) {
        return glfwMods(e.modifiers());
    }

    public static KeyEvent keyEvent(int key, int scancode, int mods) {
        int sc = sdlScancode(key) != 0 ? sdlScancode(key) : scancode;
        int sdlMods = sdlMods(mods);
        return new KeyEvent(sc, keycode(sc, sdlMods, key), sdlMods, false);
    }

    /** SDL's key code for a scancode under the current layout; without SDL, the US layout's. */
    private static int keycode(int scancode, int sdlMods, int glfwKey) {
        try {
            return SDLKeyboard.SDL_GetKeyFromScancode(scancode, (short) sdlMods, false);
        } catch (Throwable noSdl) {
            // Printable GLFW keys are named after their US character; SDL's codes for others carry the scancode.
            return glfwKey >= 32 && glfwKey <= 96 ? Character.toLowerCase(glfwKey) : scancode | 0x40000000;
        }
    }

    public static boolean keyIs(KeyEvent e, int key, int scancode) {
        return key(e) == key && e.key() == scancode;
    }

    // ---- characters: 26.4's carry no modifiers ----

    public static int codepoint(CharacterEvent e) {
        return e.codepoint();
    }

    public static int charMods(CharacterEvent e) {
        return currentMods();
    }

    public static CharacterEvent charEvent(int codepoint, int mods) {
        return new CharacterEvent(codepoint);
    }

    // ---- mouse buttons ----

    public static int button(MouseButtonInfo info) {
        return glfwButton(info.button());
    }

    public static int buttonMods(MouseButtonInfo info) {
        return glfwMods(info.modifiers());
    }

    public static MouseButtonInfo buttonInfo(int button, int mods) {
        return new MouseButtonInfo(sdlButton(button), sdlMods(mods));
    }

    public static int mouseButton(MouseButtonEvent e) {
        return button(e.buttonInfo());
    }

    // ---- keyboard state ----

    private static Window window() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.getWindow();
    }

    public static int currentMods() {
        if (window() == null) return 0;
        try {
            return glfwMods(SDLKeyboard.SDL_GetModState());
        } catch (Throwable noSdl) {
            return 0;
        }
    }

    public static boolean isKeyDown(long handle, int key) {
        return window() != null && InputConstants.isKeyDown(sdlScancode(key));
    }

    public static InputConstants.Key getKey(int key, int scancode) {
        return InputConstants.getKey(keyEvent(key, scancode, 0));
    }

    /**
     * KEYSYM and SCANCODE share one ordinal now, so old enum switches can prefix a keyboard name with
     * "scancode.". Keep numeric scancodes raw, even for single digits that also name number-row keys.
     */
    public static InputConstants.Key namedKey(String name) {
        if (!name.startsWith("scancode.")) return InputConstants.getKey(name);
        String suffix = name.substring("scancode.".length());
        if (!suffix.isEmpty() && suffix.chars().allMatch(Character::isDigit)) {
            return InputConstants.Type.KEYBOARD.getOrCreate(Integer.parseInt(suffix));
        }
        return InputConstants.getKey("key.keyboard." + suffix);
    }

    /** A mod may assign the context before registration, or change it after Fabric has registered the key. */
    public static void setKeyConflictContext(KeyMapping key, IKeyConflictContext context) {
        InputForge.rememberContext(key, context);
        ForgeKeys.updateContext(key, context);
    }

    /** KEYSYM and SCANCODE became KEYBOARD, which counts in SDL scancodes; mouse buttons are renumbered. */
    public static int bindingKey(InputConstants.Type type, int value) {
        return type == InputConstants.Type.MOUSE ? sdlButton(value) : sdlScancode(value);
    }

    /** Replaces {@code Type.getOrCreate(int)} for old mods, which pass GLFW's numbers. */
    public static InputConstants.Key keyOf(InputConstants.Type type, int value) {
        return type.getOrCreate(bindingKey(type, value));
    }

    /** Replaces {@code Key.getValue()} for old mods, which compare it with GLFW's numbers. */
    public static int valueOf(InputConstants.Key key) {
        return key.getType() == InputConstants.Type.MOUSE ? glfwButton(key.getValue()) : glfwKey(key.getValue());
    }

    /** Replaces 1.21.9's {@code InputConstants.isKeyDown(Window, int)}, given GLFW's key number. */
    public static boolean isKeyDownIn(Window w, int key) {
        return InputConstants.isKeyDown(sdlScancode(key));
    }

    /** {@code MouseButtonEvent.modifiers()} in GLFW's bits, for mods made before 26.1. */
    public static int mouseMods(MouseButtonEvent e) {
        return glfwMods(e.modifiers());
    }

    /** Replaces {@code MouseHandler.xpos()}, gone in 26.4: the pointer in window pixels. */
    public static double mouseXpos(net.minecraft.client.MouseHandler mouse) {
        return ((dev.universalcraft.input.mixin.MouseHandlerAccess) mouse).universalcraft$xpos();
    }

    public static double mouseYpos(net.minecraft.client.MouseHandler mouse) {
        return ((dev.universalcraft.input.mixin.MouseHandlerAccess) mouse).universalcraft$ypos();
    }

    /** GLFW's CURSOR_DISABLED grabbed the mouse; anything else released it. */
    public static void grabOrRelease(long handle, int mode, double x, double y) {
        Window w = window();
        if (w == null) return;
        if (mode == 0x34003) InputConstants.grabMouse(w, x, y);
        else InputConstants.releaseMouse(w, x, y);
    }

    public static long handle(Window w) {
        return w.handle();
    }

    // ---- what KeyboardHandler.keyPress, charTyped and MouseHandler.onPress used to receive ----

    public static int pressKey(long handle, int action, KeyEvent e) {
        return key(e);
    }

    public static int pressScancode(long handle, int action, KeyEvent e) {
        return scancode(e);
    }

    /** GLFW: 0 release, 1 press, 2 repeat. */
    public static int pressAction(long handle, int action, KeyEvent e) {
        return action == InputConstants.REPEAT || action == InputConstants.PRESS && e.repeat() ? 2 : action == InputConstants.PRESS ? 1 : 0;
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
