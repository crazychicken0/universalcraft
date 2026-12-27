package dev.universalcraft.core;

import dev.universalcraft.shim.InputBridge;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * input2.rules, run on old mod classes made with ASM against the real 1.21.10 game classes. The rules file is read
 * as bundled and put into Mojang's names, which the test classpath uses.
 */
public class InputRulesTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    // ---- intermediary to Mojang, for the names input2.rules uses ----

    private static final Map<String, String> NAMES = new HashMap<>();

    static {
        String[] c = {
            "class_364", "net/minecraft/client/gui/components/events/GuiEventListener", "class_11909", "net/minecraft/client/input/MouseButtonEvent",
            "class_11908", "net/minecraft/client/input/KeyEvent", "class_11905", "net/minecraft/client/input/CharacterEvent",
            "class_11910", "net/minecraft/client/input/MouseButtonInfo", "class_11907", "net/minecraft/client/input/InputWithModifiers",
            "class_339", "net/minecraft/client/gui/components/AbstractWidget", "class_4264", "net/minecraft/client/gui/components/AbstractButton",
            "class_465", "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen", "class_437", "net/minecraft/client/gui/screens/Screen",
            "class_310", "net/minecraft/client/Minecraft", "class_3675$class_306", "com/mojang/blaze3d/platform/InputConstants$Key",
            "class_3675$class_307", "com/mojang/blaze3d/platform/InputConstants$Type", "class_3675", "com/mojang/blaze3d/platform/InputConstants",
            "class_304$class_11900", "net/minecraft/client/KeyMapping$Category", "class_304", "net/minecraft/client/KeyMapping",
            "class_1041", "com/mojang/blaze3d/platform/Window", "class_8089", "net/minecraft/client/gui/components/tabs/TabNavigationBar",
        };
        for (int i = 0; i < c.length; i += 2) NAMES.put("net/minecraft/" + c[i], c[i + 1]);
        String[] m = {
            "method_25402", "mouseClicked", "method_25406", "mouseReleased", "method_25403", "mouseDragged", "method_25404", "keyPressed",
            "method_16803", "keyReleased", "method_25400", "charTyped", "method_25401", "mouseScrolled", "method_25348", "onClick",
            "method_25357", "onRelease", "method_25349", "onDrag", "method_25351", "isValidClickButton", "method_25361", "clicked",
            "method_25306", "onPress", "method_2381", "hasClickedOutside", "method_2384", "checkHotbarKeyPressed",
            "method_30107", "checkHotbarMouseClicked", "method_25441", "hasControlDown", "method_25442", "hasShiftDown",
            "method_25443", "hasAltDown", "method_25436", "isCut", "method_25438", "isCopy", "method_25437", "isPaste",
            "method_25439", "isSelectAll", "field_1703", "ON_OSX", "method_15987", "isKeyDown", "method_15985", "getKey",
            "method_15984", "grabOrReleaseMouse", "method_1423", "getCategory", "method_1417", "matches", "method_1433", "matchesMouse",
            "method_48988", "keyPressed",
        };
        for (int i = 0; i < m.length; i += 2) NAMES.put(m[i], m[i + 1]);
    }

    private static String mojang(String rule) {
        // Longest first, so that nested class names are not cut in two.
        List<String> keys = new ArrayList<>(NAMES.keySet());
        keys.sort((a, b) -> b.length() - a.length());
        for (String k : keys) rule = rule.replaceAll(java.util.regex.Pattern.quote(k) + "(?![0-9])", java.util.regex.Matcher.quoteReplacement(NAMES.get(k)));
        return rule;
    }

    private static Rules rules() throws Exception {
        List<String> lines = new ArrayList<>();
        try (InputStream in = Rules.class.getResourceAsStream("/universalcraft/rules/input2.rules")) {
            for (String l : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList()) {
                String s = l.replaceAll("(^|\\s)#.*", "").strip();
                // The handler methods were renamed as well as changed (onPress became onButton); covered by MixinTest-like runs only.
                if (s.isEmpty() || s.contains("class_309") || s.contains("class_312")) continue;
                lines.add(mojang(s));
            }
        }
        for (String l : lines) assertFalse(l.matches(".*(class|method|field)_\\d+.*"), "untranslated name in test: " + l);
        Rules r = Rules.of(lines.toArray(String[]::new));
        r.source("1.21.8");
        return r;
    }

    // ---- the game as the converter sees it: real classes, read from the test classpath ----

    private static void read(String name, Map<String, ClassInfo> into) throws Exception {
        if (into.containsKey(name) || name.startsWith("java/")) return;
        try (InputStream in = InputRulesTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            if (in == null) return;
            ClassInfo c = ClassInfo.read(in.readAllBytes());
            into.put(name, c);
            if (c.superName != null) read(c.superName, into);
            for (String i : c.interfaces) read(i, into);
        }
    }

    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen", LISTENER = "net/minecraft/client/gui/components/events/GuiEventListener",
            BUTTON = "net/minecraft/client/gui/components/AbstractButton", KEYS = "net/minecraft/client/KeyMapping",
            ME = "dev/universalcraft/core/InputRulesTest", COMPONENT = "net/minecraft/network/chat/Component";

    /** Converts the old mod classes with input2.rules and loads them. */
    private static ClassLoader convert(Map<String, byte[]> mod) throws Exception {
        Map<String, ClassInfo> game = new HashMap<>();
        for (String g : List.of(SCREEN, LISTENER, BUTTON, KEYS, "net/minecraft/client/gui/components/AbstractWidget")) read(g, game);
        Map<String, ClassInfo> mine = new HashMap<>();
        mod.forEach((n, b) -> mine.put(n, ClassInfo.read(b)));
        Universe now = new Universe(List.of(game, mine));
        Rules r = rules();
        Map<String, byte[]> out = new HashMap<>();
        mod.forEach((n, b) -> out.put(n.replace('/', '.'), r.members(b, now)));
        return new ClassLoader(InputRulesTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = out.get(name);
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
    }

    private static void method(ClassWriter w, int access, String name, String desc, Consumer<MethodVisitor> code) {
        MethodVisitor m = w.visitMethod(access, name, desc, null, null);
        m.visitCode();
        code.accept(m);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    // ---- what the old code saw ----

    static final List<String> SEEN = new ArrayList<>();
    static final StringBuilder TYPED = new StringBuilder();
    static Object pressInput;

    public static void oldClick(double x, double y, int button) {
        SEEN.add("click " + x + " " + y + " " + button);
    }

    public static void oldKey(int key, int scancode, int mods) {
        SEEN.add("key " + key + " " + scancode + " " + mods);
    }

    public static void oldChar(char c, int mods) {
        TYPED.append(c);
        SEEN.add("char " + (int) c + " " + mods);
    }

    public static void oldScroll(double x, double y, double delta) {
        SEEN.add("scroll " + x + " " + y + " " + delta);
    }

    public static void oldOnClick(double x, double y) {
        SEEN.add("onClick " + x + " " + y);
    }

    public static void oldPress() {
        SEEN.add("onPress");
        pressInput = InputBridge.pressInput();
    }

    /** A widget written for the new game, that the old screen passes its input on to. */
    public static final class Child implements GuiEventListener {
        final List<Object> got = new ArrayList<>();
        boolean doubled;

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            got.add(e);
            doubled = doubleClick;
            return true;
        }

        @Override
        public boolean keyPressed(KeyEvent e) {
            got.add(e);
            return true;
        }

        @Override
        public boolean charTyped(CharacterEvent e) {
            got.add(e);
            return true;
        }

        @Override
        public void setFocused(boolean focused) {}

        @Override
        public boolean isFocused() {
            return false;
        }
    }

    public static Child child;

    private static final String CHILD = "L" + LISTENER + ";";

    /** An old screen: each input method reports its numbers, passes them to {@link #child}, and calls super. */
    private static byte[] oldScreen() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/OldScreen", null, SCREEN, null);
        method(w, Opcodes.ACC_PUBLIC, "<init>", "()V", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitLdcInsn("old");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, COMPONENT, "literal", "(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;", true);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "<init>", "(L" + COMPONENT + ";)V", false);
            m.visitInsn(Opcodes.RETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "mouseClicked", "(DDI)Z", m -> {
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitVarInsn(Opcodes.ILOAD, 5);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldClick", "(DDI)V", false);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitVarInsn(Opcodes.ILOAD, 5);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "mouseClicked", "(DDI)Z", false);
            m.visitInsn(Opcodes.POP);
            m.visitFieldInsn(Opcodes.GETSTATIC, ME, "child", "L" + ME + "$Child;");
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitVarInsn(Opcodes.ILOAD, 5);
            m.visitMethodInsn(Opcodes.INVOKEINTERFACE, LISTENER, "mouseClicked", "(DDI)Z", true);
            m.visitInsn(Opcodes.IRETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "keyPressed", "(III)Z", m -> {
            for (int i = 1; i <= 3; i++) m.visitVarInsn(Opcodes.ILOAD, i);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldKey", "(III)V", false);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            for (int i = 1; i <= 3; i++) m.visitVarInsn(Opcodes.ILOAD, i);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "keyPressed", "(III)Z", false);
            m.visitInsn(Opcodes.POP);
            m.visitFieldInsn(Opcodes.GETSTATIC, ME, "child", "L" + ME + "$Child;");
            for (int i = 1; i <= 3; i++) m.visitVarInsn(Opcodes.ILOAD, i);
            m.visitMethodInsn(Opcodes.INVOKEINTERFACE, LISTENER, "keyPressed", "(III)Z", true);
            m.visitInsn(Opcodes.IRETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "charTyped", "(CI)Z", m -> {
            m.visitVarInsn(Opcodes.ILOAD, 1);
            m.visitVarInsn(Opcodes.ILOAD, 2);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldChar", "(CI)V", false);
            m.visitFieldInsn(Opcodes.GETSTATIC, ME, "child", "L" + ME + "$Child;");
            m.visitVarInsn(Opcodes.ILOAD, 1);
            m.visitVarInsn(Opcodes.ILOAD, 2);
            m.visitMethodInsn(Opcodes.INVOKEINTERFACE, LISTENER, "charTyped", "(CI)Z", true);
            m.visitInsn(Opcodes.IRETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "mouseScrolled", "(DDD)Z", m -> {
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitVarInsn(Opcodes.DLOAD, 5);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldScroll", "(DDD)V", false);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitVarInsn(Opcodes.DLOAD, 5);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, SCREEN, "mouseScrolled", "(DDD)Z", false);
            m.visitInsn(Opcodes.IRETURN);
        });
        method(w, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "shift", "()Z", m -> {
            m.visitMethodInsn(Opcodes.INVOKESTATIC, SCREEN, "hasShiftDown", "()Z", false);
            m.visitInsn(Opcodes.IRETURN);
        });
        method(w, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "copy", "(I)Z", m -> {
            m.visitVarInsn(Opcodes.ILOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, SCREEN, "isCopy", "(I)Z", false);
            m.visitInsn(Opcodes.IRETURN);
        });
        w.visitEnd();
        return w.toByteArray();
    }

    /** An old button: overrides onPress() and onClick(double, double), which calls super. */
    private static byte[] oldButton() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/OldButton", null, BUTTON, null);
        method(w, Opcodes.ACC_PUBLIC, "<init>", "()V", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            for (int i = 0; i < 4; i++) m.visitIntInsn(Opcodes.BIPUSH, 20);
            m.visitLdcInsn("b");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, COMPONENT, "literal", "(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;", true);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, BUTTON, "<init>", "(IIIIL" + COMPONENT + ";)V", false);
            m.visitInsn(Opcodes.RETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "onPress", "()V", m -> {
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldPress", "()V", false);
            m.visitInsn(Opcodes.RETURN);
        });
        method(w, Opcodes.ACC_PUBLIC, "onClick", "(DD)V", m -> {
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, ME, "oldOnClick", "(DD)V", false);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitVarInsn(Opcodes.DLOAD, 1);
            m.visitVarInsn(Opcodes.DLOAD, 3);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, BUTTON, "onClick", "(DD)V", false);
            m.visitInsn(Opcodes.RETURN);
        });
        w.visitEnd();
        return w.toByteArray();
    }

    /** Old key mapping code: a mod category given as a string, and read back. */
    private static byte[] oldKeys() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/OldKeys", null, "java/lang/Object", null);
        method(w, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "(Ljava/lang/String;)L" + KEYS + ";", m -> {
            m.visitTypeInsn(Opcodes.NEW, KEYS);
            m.visitInsn(Opcodes.DUP);
            m.visitLdcInsn("key.uc." + System.nanoTime());
            m.visitIntInsn(Opcodes.BIPUSH, 82);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, KEYS, "<init>", "(Ljava/lang/String;ILjava/lang/String;)V", false);
            m.visitInsn(Opcodes.ARETURN);
        });
        method(w, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "category", "(L" + KEYS + ";)Ljava/lang/String;", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, KEYS, "getCategory", "()Ljava/lang/String;", false);
            m.visitInsn(Opcodes.ARETURN);
        });
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassLoader loader;

    private static Class<?> mod(String name) throws Exception {
        if (loader == null) loader = convert(Map.of("test/OldScreen", oldScreen(), "test/OldButton", oldButton(), "test/OldKeys", oldKeys()));
        return loader.loadClass(name);
    }

    private static GuiEventListener screen() throws Exception {
        return (GuiEventListener) mod("test.OldScreen").getConstructor().newInstance();
    }

    @BeforeEach
    void reset() {
        SEEN.clear();
        TYPED.setLength(0);
        child = new Child();
        pressInput = null;
    }

    @Test
    void aClickReachesTheOldOverrideAndThePassedOnEventIsTheOriginal() throws Exception {
        MouseButtonEvent e = new MouseButtonEvent(12.5, 30, new MouseButtonInfo(1, 2 | 1));
        assertTrue(screen().mouseClicked(e, true));
        assertEquals(List.of("click 12.5 30.0 1"), SEEN);
        assertSame(e, child.got.get(0), "the modifiers would be lost if the event were made anew");
        assertTrue(child.doubled, "the double click flag crosses the old method");
    }

    @Test
    void aClickInOtherCoordinatesKeepsItsButtonModifiersAndDoubleClick() {
        MouseButtonEvent e = new MouseButtonEvent(10, 10, new MouseButtonInfo(0, 4));
        InputBridge.enterClick(e, true);
        try {
            MouseButtonEvent moved = InputBridge.click(3, 4, 0);
            assertEquals(e.buttonInfo(), moved.buttonInfo());
            assertEquals(3, moved.x());
            assertTrue(InputBridge.clickDouble(3, 4, 0));
            assertFalse(InputBridge.clickDouble(3, 4, 1), "another button is another click");
        } finally {
            InputBridge.leftClick(true, e, true);
        }
        assertEquals(0, InputBridge.click(1, 1, 0).modifiers(), "nothing is remembered after the call");
    }

    @Test
    void keysKeepScancodeAndModifiers() throws Exception {
        KeyEvent e = new KeyEvent(65, 30, 2);
        assertTrue(screen().keyPressed(e));
        assertEquals(List.of("key 65 30 2"), SEEN);
        assertSame(e, child.got.get(0));
    }

    @Test
    void aCharacterOutsideTheBasicPlaneArrivesAsTwoHalves() throws Exception {
        String face = new String(Character.toChars(0x1F600));
        assertTrue(screen().charTyped(new CharacterEvent(0x1F600, 0)));
        assertEquals(face, TYPED.toString());
        assertEquals(2, child.got.size());
        TYPED.setLength(0);
        assertTrue(screen().charTyped(new CharacterEvent('q', 1)));
        assertEquals("q", TYPED.toString());
        assertEquals(1, ((CharacterEvent) child.got.get(2)).modifiers());
    }

    @Test
    void oneScrollDeltaIsTheVerticalOne() throws Exception {
        assertFalse(screen().mouseScrolled(1, 2, 0.5, -3));
        assertEquals(List.of("scroll 1.0 2.0 -3.0"), SEEN);
    }

    @Test
    void aButtonsOldOnClickCallsSuperWhichPressesItWithTheOriginalEvent() throws Exception {
        Object b = mod("test.OldButton").getConstructor().newInstance();
        MouseButtonEvent e = new MouseButtonEvent(25, 26, new MouseButtonInfo(0, 1));
        ((net.minecraft.client.gui.components.AbstractWidget) b).onClick(e, false);
        assertEquals(List.of("onClick 25.0 26.0", "onPress"), SEEN);
        assertSame(e, pressInput, "the game's onClick passed the event on, and the old onPress could still find it");
    }

    @Test
    void aButtonPressedWithoutAnEventGetsTheModifiersHeldNow() throws Exception {
        Object b = mod("test.OldButton").getConstructor().newInstance();
        InputWithModifiers key = new KeyEvent(257, 28, 0);
        ((net.minecraft.client.gui.components.AbstractButton) b).onPress(key);
        assertSame(key, pressInput);
        assertNotNull(InputBridge.pressInput());
    }

    @Test
    void modCategoriesKeepTheirTranslationKey() throws Exception {
        Class<?> keys = mod("test.OldKeys");
        KeyMapping mine = (KeyMapping) keys.getMethod("make", String.class).invoke(null, "key.categories.uctest");
        assertEquals("key.categories.uctest", InputBridge.labelOf(mine.getCategory()));
        assertEquals("key.categories.uctest", keys.getMethod("category", KeyMapping.class).invoke(null, mine));
        assertEquals(82, mine.getDefaultKey().getValue());
        KeyMapping again = (KeyMapping) keys.getMethod("make", String.class).invoke(null, "key.categories.uctest");
        assertSame(mine.getCategory(), again.getCategory(), "one category per string");
        KeyMapping vanilla = (KeyMapping) keys.getMethod("make", String.class).invoke(null, "key.categories.inventory");
        assertSame(KeyMapping.Category.INVENTORY, vanilla.getCategory());
        assertEquals("key.categories.inventory", keys.getMethod("category", KeyMapping.class).invoke(null, vanilla));
    }

    @Test
    void screenHelpersWorkWithoutAGame() throws Exception {
        Class<?> s = mod("test.OldScreen");
        assertEquals(false, s.getMethod("shift").invoke(null));
        assertEquals(false, s.getMethod("copy", int.class).invoke(null, 'C'));
    }

    @Test
    void theRulesFitTheGame() throws Exception {
        Map<String, ClassInfo> game = new HashMap<>();
        for (String g : List.of(SCREEN, LISTENER, BUTTON, KEYS, "net/minecraft/client/gui/components/AbstractWidget",
                "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen", "com/mojang/blaze3d/platform/InputConstants",
                "net/minecraft/client/Minecraft", "net/minecraft/client/input/MouseButtonEvent", "net/minecraft/client/input/KeyEvent",
                "net/minecraft/client/input/CharacterEvent", "net/minecraft/client/input/MouseButtonInfo", "net/minecraft/client/KeyMapping$Category",
                "com/mojang/blaze3d/platform/InputConstants$Key", "com/mojang/blaze3d/platform/InputConstants$Type")) read(g, game);
        assertEquals(List.of(), rules().check(game));
    }
}
