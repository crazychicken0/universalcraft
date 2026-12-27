package dev.universalcraft.core;

import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataGenOnlyTest {
    public static class Tick extends Event { }

    /** Shared by the game and data generation, like Mantle's loadables. */
    public static class Shared {
        public static int calls;

        public static void both() {
            calls++;
        }
    }

    public static class Provider {
        void run() {
            Shared.both();
            new Deeper();
        }
    }

    public static class Deeper { }

    public static class FromLambda { }

    /** Only data generation makes one, but the game checks for it, so the JVM may load it. */
    public static class Checked { }

    public static class Main {
        @SubscribeEvent
        public static void onTick(Tick t) {
            Shared.both();
            Object o = t;
            if (o instanceof Checked) Shared.both();
        }

        @SubscribeEvent
        public static void onData(GatherDataEvent e) {
            new Provider().run();
            new Checked();
            Runnable r = () -> new FromLambda();
            r.run();
            helper();
        }

        private static void helper() {
            new Deeper();
        }
    }

    private static final List<Class<?>> ALL = List.of(Tick.class, Shared.class, Provider.class, Deeper.class, FromLambda.class, Checked.class, Main.class);

    private static String name(Class<?> c) {
        return c.getName().replace('.', '/');
    }

    private static byte[] bytes(Class<?> c) throws IOException {
        try (InputStream in = c.getResourceAsStream(c.getSimpleName().isEmpty() ? null : c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class")) {
            return in.readAllBytes();
        }
    }

    private static Map<String, byte[]> files() throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (Class<?> c : ALL) files.put(name(c) + ".class", bytes(c));
        return files;
    }

    @Test
    void findsWhatOnlyDataGenerationReaches() throws IOException {
        DataGenOnly d = new DataGenOnly(List.of(files()), Set.of());
        assertEquals(Set.of(name(Provider.class), name(Deeper.class), name(FromLambda.class)), d.classesOnly);
        String main = name(Main.class) + ".";
        assertTrue(d.methodsOnly.contains(main + "onData(Lnet/minecraftforge/data/event/GatherDataEvent;)V"));
        assertTrue(d.methodsOnly.contains(main + "helper()V"));
        assertTrue(d.methodsOnly.stream().anyMatch(m -> m.startsWith(main + "lambda$onData$")));
        assertFalse(d.methodsOnly.stream().anyMatch(m -> m.contains("onTick")));
        assertFalse(d.classesOnly.contains(name(Shared.class)));
    }

    @Test
    void codeOnlyDataGenerationCallsThrowsAndProblemsThereAreWarnings() throws Exception {
        Map<String, byte[]> files = files();
        DataGenOnly d = new DataGenOnly(List.of(files), Set.of());
        byte[] stripped = d.strip(files.get(name(Main.class) + ".class"));
        Class<?> c = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(Main.class.getName(), stripped, 0, stripped.length);
            }
        }.define();
        var e = assertThrows(InvocationTargetException.class, () -> c.getMethod("onData", GatherDataEvent.class).invoke(null, (Object) null));
        assertInstanceOf(UnsupportedOperationException.class, e.getCause());
        c.getMethod("onTick", Tick.class).invoke(null, new Tick());
        assertEquals(1, Shared.calls);

        Report r = new Report();
        r.blockers.add("missing class net/minecraftforge/common/data/ExistingFileHelper (used by " + name(Provider.class) + ")");
        r.blockers.add("overrides the Forge-only hook x.y(), which nothing calls (in " + Deeper.class.getName() + ")");
        r.blockers.add("missing member net/minecraft/X.y()V (used by " + name(Shared.class) + ".both)");
        d.demote(r, files.keySet());
        assertEquals(1, r.blockers.size());
        assertTrue(r.blockers.iterator().next().contains("Shared"));
        assertTrue(r.warnings.stream().anyMatch(w -> w.startsWith("2 problems")));
    }

    @Test
    void nothingChangesWithoutDataGeneration() throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (Class<?> c : List.of(Tick.class, Shared.class)) files.put(name(c) + ".class", bytes(c));
        assertTrue(new DataGenOnly(List.of(files), Set.of()).isEmpty());
    }
}
