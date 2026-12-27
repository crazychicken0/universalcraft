package dev.universalcraft.shim;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Input methods that took numbers until 1.21.8 and take event objects since 1.21.9, for {@code input2.rules}.
 *
 * <p>When the game calls the new method of a mod class that overrides the old one, the forwarding method first hands
 * the event to {@link #enterClick} and friends, then calls the old method with the event's numbers. If the old method
 * passes those numbers on, to {@code super} or to a child widget, the event is looked up again here, so modifiers,
 * double clicks and everything else the numbers do not carry arrive unchanged. Only an event an old mod makes up itself
 * is built anew, with the modifiers held at the time. Events are kept per thread only while such a call is running.
 */
public final class InputBridge {
    private InputBridge() {}

    /** An event that a forwarding method is handing to an old method, and whether it was a double click. */
    private record Active(Object event, boolean doubled, long since) { }

    private static final ThreadLocal<ArrayDeque<Active>> STACK = ThreadLocal.withInitial(ArrayDeque::new);
    /** Kept small: an exception thrown by an old method skips the matching leave call. */
    private static final int MAX = 32;
    /** No input is handled for this long, so an entry this old was left behind by such an exception. */
    private static final long STALE = 2_000_000_000L;

    private static ArrayDeque<Active> active() {
        ArrayDeque<Active> all = STACK.get();
        long now = System.nanoTime();
        while (!all.isEmpty() && now - all.peekLast().since > STALE) all.removeLast();
        return all;
    }

    private static void enter(Object event, boolean doubled) {
        ArrayDeque<Active> all = active();
        if (all.size() >= MAX) all.removeLast();
        all.push(new Active(event, doubled, System.nanoTime()));
    }

    private static void leave(Object event) {
        for (Iterator<Active> i = active().iterator(); i.hasNext(); ) {
            if (i.next().event == event) {
                i.remove();
                return;
            }
        }
    }

    // ---- before= and back= of the forwarding methods ----

    public static void enterClick(MouseButtonEvent e, boolean doubled) {
        enter(e, doubled);
    }

    public static void enterMouse(MouseButtonEvent e) {
        enter(e, false);
    }

    public static void enterDrag(MouseButtonEvent e, double dx, double dy) {
        enter(e, false);
    }

    public static void enterKey(KeyEvent e) {
        enter(e, false);
    }

    public static void enterChar(CharacterEvent e) {
        enter(e, false);
    }

    public static void enterPress(InputWithModifiers e) {
        enter(e, false);
    }

    public static boolean leftClick(boolean result, MouseButtonEvent e, boolean doubled) {
        leave(e);
        return result;
    }

    public static boolean leftMouse(boolean result, MouseButtonEvent e) {
        leave(e);
        return result;
    }

    public static boolean leftDrag(boolean result, MouseButtonEvent e, double dx, double dy) {
        leave(e);
        return result;
    }

    public static boolean leftKey(boolean result, KeyEvent e) {
        leave(e);
        return result;
    }

    public static void leaveClick(MouseButtonEvent e, boolean doubled) {
        leave(e);
    }

    public static void leaveMouse(MouseButtonEvent e) {
        leave(e);
    }

    public static void leaveDrag(MouseButtonEvent e, double dx, double dy) {
        leave(e);
    }

    public static void leavePress(InputWithModifiers e) {
        leave(e);
    }

    /**
     * Old code received a character outside the Basic Multilingual Plane as two calls, one per UTF-16 unit. The
     * forwarding method made the first; this makes the second.
     */
    public static boolean leftChar(boolean result, GuiEventListener self, CharacterEvent e) {
        leave(e);
        int cp = InputKeys.codepoint(e);
        if (Character.charCount(cp) == 1) return result;
        Method old = OLD_CHAR_TYPED.get(self.getClass());
        if (old == null) return result;
        try {
            return (Boolean) old.invoke(self, Character.lowSurrogate(cp), InputKeys.charMods(e)) || result;
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException("could not pass the second half of a character to " + self.getClass().getName(), x);
        }
    }

    /** The old {@code charTyped(char, int)}, under intermediary or Mojang's name depending on the target. */
    private static final ClassValue<Method> OLD_CHAR_TYPED = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> c) {
            for (String name : new String[] {"method_25400", "charTyped"}) {
                try {
                    Method m = c.getMethod(name, char.class, int.class);
                    if (m.getReturnType() != boolean.class) continue;
                    m.setAccessible(true);
                    return m;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // not under this name
                }
            }
            return null;
        }
    };

    // ---- down=: the numbers an old override receives ----

    public static double clickX(MouseButtonEvent e, boolean doubled) {
        return e.x();
    }

    public static double clickY(MouseButtonEvent e, boolean doubled) {
        return e.y();
    }

    public static int clickButton(MouseButtonEvent e, boolean doubled) {
        return InputKeys.button(e.buttonInfo());
    }

    public static double mouseX(MouseButtonEvent e) {
        return e.x();
    }

    public static double mouseY(MouseButtonEvent e) {
        return e.y();
    }

    public static int mouseButton(MouseButtonEvent e) {
        return InputKeys.button(e.buttonInfo());
    }

    public static double dragX(MouseButtonEvent e, double dx, double dy) {
        return e.x();
    }

    public static double dragY(MouseButtonEvent e, double dx, double dy) {
        return e.y();
    }

    public static int dragButton(MouseButtonEvent e, double dx, double dy) {
        return InputKeys.button(e.buttonInfo());
    }

    public static char charOf(CharacterEvent e) {
        int cp = InputKeys.codepoint(e);
        return Character.charCount(cp) == 1 ? (char) cp : Character.highSurrogate(cp);
    }

    /** The button of the mouse event being handled, for {@code hasClickedOutside}, which no longer receives it. */
    public static int activeButton(double x) {
        for (Active a : active()) if (a.event instanceof MouseButtonEvent m) return mouseButton(m);
        return 0;
    }

    // ---- up=: an event for numbers an old mod passes on ----

    private static MouseButtonEvent mouse(double x, double y, int button, boolean anyButton) {
        MouseButtonEvent near = null;
        for (Active a : active()) {
            if (!(a.event instanceof MouseButtonEvent m) || !anyButton && mouseButton(m) != button) continue;
            if (m.x() == x && m.y() == y) return m;
            if (near == null) near = m;
        }
        // The same click, passed on in a child's coordinates.
        if (near != null) return new MouseButtonEvent(x, y, near.buttonInfo());
        return null;
    }

    private static boolean doubled(MouseButtonEvent made) {
        if (made == null) return false;
        for (Active a : active()) {
            if (a.event instanceof MouseButtonEvent m && m.buttonInfo().equals(made.buttonInfo())) return a.doubled;
        }
        return false;
    }

    public static MouseButtonEvent click(double x, double y, int button) {
        MouseButtonEvent m = mouse(x, y, button, false);
        return m != null ? m : new MouseButtonEvent(x, y, InputKeys.buttonInfo(button, InputKeys.currentMods()));
    }

    public static boolean clickDouble(double x, double y, int button) {
        return doubled(mouse(x, y, button, false));
    }

    /** {@code onClick(double, double)} and friends were only called for the left button, unless a widget allowed more. */
    public static MouseButtonEvent clickAt(double x, double y) {
        MouseButtonEvent m = mouse(x, y, 0, true);
        return m != null ? m : new MouseButtonEvent(x, y, InputKeys.buttonInfo(0, InputKeys.currentMods()));
    }

    public static boolean clickAtDouble(double x, double y) {
        return doubled(mouse(x, y, 0, true));
    }

    public static MouseButtonEvent mouseFor(int button) {
        for (Active a : active()) if (a.event instanceof MouseButtonEvent m && mouseButton(m) == button) return m;
        return new MouseButtonEvent(0, 0, InputKeys.buttonInfo(button, InputKeys.currentMods()));
    }

    public static MouseButtonInfo info(int button) {
        for (Active a : active()) if (a.event instanceof MouseButtonEvent m && mouseButton(m) == button) return m.buttonInfo();
        return InputKeys.buttonInfo(button, InputKeys.currentMods());
    }

    public static KeyEvent key(int key, int scancode, int mods) {
        for (Active a : active()) {
            if (a.event instanceof KeyEvent k && InputKeys.keyIs(k, key, scancode) && InputKeys.mods(k) == mods) return k;
        }
        return InputKeys.keyEvent(key, scancode, mods);
    }

    /** For {@code matches(int, int)} and {@code checkHotbarKeyPressed(int, int)}, which did not receive modifiers. */
    public static KeyEvent keyFor(int key, int scancode) {
        for (Active a : active()) if (a.event instanceof KeyEvent k && InputKeys.keyIs(k, key, scancode)) return k;
        return InputKeys.keyEvent(key, scancode, InputKeys.currentMods());
    }

    /** Each UTF-16 unit is passed on as it came, so a character split in two arrives as the same two halves. */
    public static CharacterEvent character(char c, int mods) {
        for (Active a : active()) {
            if (a.event instanceof CharacterEvent e && InputKeys.codepoint(e) == c && InputKeys.charMods(e) == mods) return e;
        }
        return InputKeys.charEvent(c, mods);
    }

    /** What pressed a button: the event being handled, or the modifiers held now with the left button. */
    public static InputWithModifiers pressInput() {
        for (Active a : active()) if (a.event instanceof InputWithModifiers i) return i;
        return InputKeys.buttonInfo(0, InputKeys.currentMods());
    }

    public static double noScroll(double vertical) {
        return 0;
    }

    // ---- helpers that moved ----

    /** Replaces {@code AbstractWidget.clicked(double, double)} (until 1.21.1): active, visible and under the pointer. */
    public static boolean clicked(AbstractWidget w, double x, double y) {
        return w.isMouseOver(x, y);
    }

    /** Old {@code TabNavigationBar.keyPressed(int)}: only the key was passed; modifiers come from the keyboard now. */
    public static boolean tabKey(net.minecraft.client.gui.components.tabs.TabNavigationBar bar, int key) {
        return bar.keyPressed(InputKeys.keyEvent(key, 0, InputKeys.currentMods()));
    }

    /** Forge's and NeoForge's {@code KeyMapping.getKey()}: the bound key, read back from what the options file saves. */
    public static com.mojang.blaze3d.platform.InputConstants.Key boundKey(KeyMapping k) {
        return com.mojang.blaze3d.platform.InputConstants.getKey(k.saveString());
    }

    private static Minecraft game() {
        return Minecraft.getInstance();
    }

    public static boolean hasControlDown() {
        return game() != null && game().hasControlDown();
    }

    public static boolean hasShiftDown() {
        return game() != null && game().hasShiftDown();
    }

    public static boolean hasAltDown() {
        return game() != null && game().hasAltDown();
    }

    private static boolean shortcut(int key, int letter) {
        return key == letter && hasControlDown() && !hasShiftDown() && !hasAltDown();
    }

    /** Old key codes are GLFW's: 'X', 'C', 'V' and 'A' are their ASCII values. */
    public static boolean isCut(int key) {
        return shortcut(key, 'X');
    }

    public static boolean isCopy(int key) {
        return shortcut(key, 'C');
    }

    public static boolean isPaste(int key) {
        return shortcut(key, 'V');
    }

    public static boolean isSelectAll(int key) {
        return shortcut(key, 'A');
    }

    /** Replaces {@code Minecraft.ON_OSX}. */
    public static boolean onOsx() {
        return Util.getPlatform() == Util.OS.OSX;
    }

    // ---- key mapping categories ----

    private static final Map<String, KeyMapping.Category> CATEGORIES = new ConcurrentHashMap<>();
    /** The translation key each category made here is shown with: the old category string, from the mod's own lang file. */
    private static final Map<KeyMapping.Category, String> LABELS = new ConcurrentHashMap<>();

    private static Map<String, KeyMapping.Category> vanilla() {
        return Map.of("key.categories.movement", KeyMapping.Category.MOVEMENT, "key.categories.misc", KeyMapping.Category.MISC,
                "key.categories.multiplayer", KeyMapping.Category.MULTIPLAYER, "key.categories.gameplay", KeyMapping.Category.GAMEPLAY,
                "key.categories.inventory", KeyMapping.Category.INVENTORY, "key.categories.creative", KeyMapping.Category.CREATIVE,
                // The interface category went; its keys (screenshot, fullscreen and the like) are under miscellaneous now.
                "key.categories.ui", KeyMapping.Category.MISC);
    }

    /** The category an old mod named with a translation key. Mods' own get one each, labelled with that key. */
    public static KeyMapping.Category category(String name) {
        KeyMapping.Category known = vanilla().get(name);
        if (known != null) return known;
        return CATEGORIES.computeIfAbsent(name, n -> {
            String path = n.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
            KeyMapping.Category c;
            try {
                c = KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("universalcraft", path));
            } catch (IllegalArgumentException taken) {
                c = KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("universalcraft", path + "_" + Integer.toHexString(n.hashCode())));
            }
            LABELS.put(c, n);
            return c;
        });
    }

    /** What {@code getCategory()} returned before: the category's translation key. */
    public static String categoryName(KeyMapping.Category c) {
        String mine = LABELS.get(c);
        if (mine != null) return mine;
        for (Map.Entry<String, KeyMapping.Category> e : vanilla().entrySet()) {
            if (e.getValue() == c && !e.getKey().equals("key.categories.ui")) return e.getKey();
        }
        return c.id().toLanguageKey("key.category");
    }

    /** For the label mixin: the old translation key of a category made here, or null. */
    public static String labelOf(KeyMapping.Category c) {
        return LABELS.get(c);
    }
}
