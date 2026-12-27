package dev.universalcraft.api;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Member;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The universal API: names no game classes, only grows, and its events carry results. */
class ApiTest {
    private static final List<String> FORBIDDEN = List.of("net/minecraft", "com/mojang", "net/minecraftforge", "net/neoforged", "net/fabricmc");

    private static List<Path> classFiles() throws IOException, URISyntaxException {
        Path dir = Path.of(UEvents.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolve("dev/universalcraft/api");
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(p -> p.toString().endsWith(".class")).sorted().toList();
        }
    }

    @Test
    void namesNoGameClasses() throws Exception {
        List<Path> files = classFiles();
        assertTrue(files.size() >= 15, "found only " + files);
        for (Path file : files) {
            // Every name a class refers to is in its constant pool, whether in a signature or in code.
            String text = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
            for (String name : FORBIDDEN) {
                assertFalse(text.contains(name) || text.contains(name.replace('/', '.')), file.getFileName() + " names " + name);
            }
        }
    }

    private static boolean visible(int modifiers) {
        return Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers);
    }

    private static List<String> members() throws Exception {
        TreeSet<String> out = new TreeSet<>();
        for (Path file : classFiles()) {
            String name = "dev.universalcraft.api." + file.getFileName().toString().replace(".class", "");
            Class<?> c = Class.forName(name);
            if (!visible(c.getModifiers()) || c.isAnonymousClass()) continue;
            out.add("type " + c.getName() + " extends " + (c.getSuperclass() == null ? "-" : c.getSuperclass().getName())
                    + " implements " + Arrays.stream(c.getInterfaces()).map(Class::getName).sorted().toList());
            List<Member> all = new ArrayList<>();
            all.addAll(Arrays.asList(c.getDeclaredFields()));
            all.addAll(Arrays.asList(c.getDeclaredConstructors()));
            all.addAll(Arrays.asList(c.getDeclaredMethods()));
            for (Member m : all) {
                if (visible(m.getModifiers()) && !m.isSynthetic()) out.add("member " + m);
            }
        }
        return new ArrayList<>(out);
    }

    @Test
    void onlyGrows() throws Exception {
        List<String> now = members();
        String listed;
        try (InputStream in = ApiTest.class.getResourceAsStream("/api-signatures.txt")) {
            listed = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> missing = listed.lines().filter(l -> !l.isBlank() && !now.contains(l)).toList();
        assertFalse(listed.isBlank(), "api-signatures.txt is missing; the API now is:\n" + String.join("\n", now));
        assertEquals(List.of(), missing, "public API members were removed or changed");
        // UHost and UEvents are for UniversalCraft's own use: what was listed of them stays, what is new need not be.
        assertEquals(List.of(), now.stream().filter(l -> !listed.lines().toList().contains(l))
                .filter(l -> !l.contains(" dev.universalcraft.api.UHost.") && !l.contains(" dev.universalcraft.api.UEvents."))
                .toList(), "add the new members to api-signatures.txt");
    }

    private record Level() implements ULevel { }

    private record Pos() implements UPos { }

    private record State() implements UBlockState { }

    private record Player() implements UPlayer { }

    @Test
    void eventsCarryResults() {
        boolean[] listening = {false};
        UEvents.listen(UBlockBreakEvent.class, () -> listening[0], e -> {
            e.setCancelled(true);
            e.setExperience(7);
        });
        assertFalse(UEvents.heard(UBlockBreakEvent.class));
        UBlockBreakEvent unheard = UEvents.post(new UBlockBreakEvent(new Level(), new Pos(), new State(), new Player()));
        assertFalse(unheard.cancelled());
        listening[0] = true;
        assertTrue(UEvents.heard(UBlockBreakEvent.class));
        UBlockBreakEvent heard = UEvents.post(new UBlockBreakEvent(new Level(), new Pos(), new State(), new Player()));
        assertTrue(heard.cancelled());
        assertEquals(7, heard.experience());
        listening[0] = false;

        UCropGrowPreEvent grow = new UCropGrowPreEvent(new Level(), new Pos(), new State(), false);
        assertFalse(grow.grows());
        grow.setDecision(Decision.ALLOW);
        assertTrue(grow.grows());
        grow.setDecision(Decision.DENY);
        assertFalse(grow.grows());
        assertTrue(new UCropGrowPreEvent(new Level(), new Pos(), new State(), true).grows());

        UMobGriefingEvent grief = new UMobGriefingEvent(new Level(), new Player(), true);
        assertTrue(grief.allowed());
        grief.setDecision(Decision.DENY);
        assertFalse(grief.allowed());

        UBlockPlaceEvent place = new UBlockPlaceEvent(new Level(), List.of(new UPlacedBlock(new Pos(), new State(), new State(), 3)), new State(), null);
        assertFalse(place.cancelled());
        assertEquals(1, place.blocks().size());
    }
}