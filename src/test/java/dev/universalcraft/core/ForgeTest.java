package dev.universalcraft.core;

import com.google.gson.JsonObject;
import dev.universalcraft.forge.ConfigFile;
import dev.universalcraft.forge.ForgeEventBus;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.IModBusEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeTest {
    @Test
    void mavenRangesBecomeFabricPredicates() {
        assertEquals(">=1.2 <2", ForgePath.versionRange("[1.2,2)"));
        assertEquals(">1", ForgePath.versionRange("(1,)"));
        assertEquals("<=3", ForgePath.versionRange("(,3]"));
        assertEquals("1.5", ForgePath.versionRange("[1.5]"));
        assertEquals(">=47", ForgePath.versionRange("47"));
        assertEquals("*", ForgePath.versionRange("[1,2),[3,4)"));
    }

    @Test
    void srgNamesMeetMojangClassesAtObfuscatedNames() {
        ClassInfo a = new ClassInfo("a", 1, "java/lang/Object", List.of());
        a.fields.put("b:I", 1);
        Names mojang = Names.proguard(List.of("net.x.Foo -> a:"));
        Names srg = Names.tsrg(List.of("tsrg2 obf srg id", "a net/minecraft/src/C_1_ 1", "\tb f_2_ 2", "\tc (La;)V m_3_ 3", "\t\t0 o p_4_ 4"),
                Map.of("a", a)::get);
        assertEquals("net/x/Foo", mojang.classes.get("a"));
        assertEquals("m_3_", srg.methods.get("a").get("c(La;)V"));
        assertEquals("f_2_", srg.fields.get("a").get("b:I"));
    }

    @Cancelable
    public static class Knock extends Event { }

    public static class Door {
        final List<String> heard = new ArrayList<>();

        @SubscribeEvent(priority = EventPriority.LOW)
        public void second(Knock k) {
            heard.add("low");
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void first(Knock k) {
            heard.add("high");
            k.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void last(Knock k) {
            heard.add("lowest");
        }
    }

    @Test
    void busRunsByPriorityAndSkipsCancelled() {
        ForgeEventBus bus = new ForgeEventBus(null, true);
        Door door = new Door();
        bus.register(door);
        assertTrue(bus.post(new Knock()));
        assertEquals(List.of("high", "lowest"), door.heard);
        bus.unregister(door);
        assertFalse(bus.post(new Knock()));
        assertEquals(2, door.heard.size());
    }

    @Test
    void legacyForgeModBusEventsWithoutMarkerCanRegister() {
        ForgeEventBus bus = new ForgeEventBus(IModBusEvent.class, true);
        List<Knock> heard = new ArrayList<>();
        bus.addListener(EventPriority.NORMAL, false, Knock.class, heard::add);
        Knock event = new Knock();
        bus.post(event);
        assertEquals(List.of(event), heard);
    }

    @Test
    void configFilesRoundTrip() {
        Map<String, Object> in = new TreeMap<>(Map.of("s", "a \"q\" \\ \n#", "n", 5, "d", 1.5, "l", List.of("x", 2), "t", Map.of("b", true), "big", 1L << 40));
        assertEquals(in, new TreeMap<>(ConfigFile.parse(ConfigFile.write(in, p -> "note\nmore"))));
        assertThrows(IllegalArgumentException.class, () -> ConfigFile.parse("a = "));
        assertThrows(IllegalArgumentException.class, () -> ConfigFile.parse("[[a]]"));
    }

    @Test
    void configCorrectsBadValuesAndKeepsGoodOnes(@TempDir Path dir) throws Exception {
        var b = new ForgeConfigSpec.Builder();
        b.comment("Section").push("general");
        var size = b.comment("How big").defineInRange("size", 5, 1, 10);
        var name = b.define("name", "x");
        var on = b.define("on", true);
        var mode = b.defineEnum("mode", EventPriority.LOW);
        b.pop();
        ForgeConfigSpec spec = b.build();
        assertEquals(5, size.get(), "the default before loading");
        Path file = dir.resolve("c.toml");
        Files.writeString(file, "[general]\nsize = 50\nname = \"kept\"\nmode = \"high\"\non = 3\n");
        spec.load(file, () -> { });
        assertEquals(10, size.get());
        assertEquals("kept", name.get());
        assertEquals(true, on.get());
        assertEquals(EventPriority.HIGH, mode.get());
        String text = Files.readString(file);
        assertTrue(text.contains("#How big\n") && text.contains("#Range: 1 ~ 10") && text.contains("#Section"), text);
        size.set(7);
        spec.save();
        spec.unload();
        assertEquals(5, size.get());
        spec.load(file, () -> { });
        assertEquals(7, size.get());
    }

    @Test
    void oldRecipesAreRewrittenOrReported() {
        Map<String, byte[]> files = new TreeMap<>();
        files.put("data/m/recipe/a.json", ("{\"type\":\"crafting_shaped\",\"pattern\":[\"x\"],\"key\":{\"x\":[{\"item\":\"m:a\"},{\"item\":\"m:b\"}],"
                + "\"y\":{\"tag\":\"m:t\"}},\"result\":{\"item\":\"m:c\",\"count\":2}}").getBytes(StandardCharsets.UTF_8));
        files.put("data/m/recipe/b.json", "{\"type\":\"minecraft:stonecutting\",\"ingredient\":{\"item\":\"m:a\"},\"result\":\"m:c\",\"count\":3}".getBytes(StandardCharsets.UTF_8));
        Report good = new Report();
        new OldRecipes(Set.of()).convert(files, good);
        assertTrue(good.ok(), () -> good.blockers.toString());
        JsonObject a = Converter.json(files.get("data/m/recipe/a.json")), b = Converter.json(files.get("data/m/recipe/b.json"));
        assertEquals("{\"x\":[\"m:a\",\"m:b\"],\"y\":\"#m:t\"}", a.get("key").toString());
        assertEquals("{\"id\":\"m:c\",\"count\":2}", a.get("result").toString());
        assertEquals("{\"id\":\"m:c\",\"count\":3}", b.get("result").toString());
        assertFalse(b.has("count"));

        files.clear();
        files.put("data/m/recipe/c.json", "{\"type\":\"minecraft:smelting\",\"conditions\":[],\"ingredient\":{\"tag\":\"forge:ores\"},\"result\":\"m:c\"}".getBytes(StandardCharsets.UTF_8));
        Report bad = new Report();
        new OldRecipes(Set.of()).convert(files, bad);
        assertEquals(1, bad.blockers.size()); // the conditions; forge:ores is shipped (tinkers21)
        assertTrue(bad.warnings.stream().noneMatch(w -> w.contains("forge:ores")), () -> bad.warnings.toString());

        files.put("data/m/recipe/c.json", "{\"type\":\"minecraft:smelting\",\"ingredient\":{\"tag\":\"forge:ingots/tin\"},\"result\":\"m:c\"}".getBytes(StandardCharsets.UTF_8));
        Report unfilled = new Report();
        new OldRecipes(Set.of()).convert(files, unfilled);
        assertTrue(unfilled.ok() && unfilled.warnings.stream().anyMatch(w -> w.contains("forge:ingots/tin")), () -> unfilled.toString());
    }

    @Test
    void forgePathInfersSmithingTrimPatternForOldSourceAnd26Target() {
        Map<String, byte[]> files = new TreeMap<>();
        files.put("data/example/trim_pattern/stripes.json", "{\"template_item\":\"example:stripes_template\"}".getBytes(StandardCharsets.UTF_8));
        files.put("data/example/recipe/trim.json", ("{\"type\":\"minecraft:smithing_trim\","
                + "\"template\":{\"item\":\"example:stripes_template\"},\"base\":{\"item\":\"minecraft:iron_chestplate\"},"
                + "\"addition\":{\"item\":\"minecraft:amethyst_shard\"}}")
                .getBytes(StandardCharsets.UTF_8));

        Report report = new Report();
        ForgePath.oldRecipes(Set.of(), true, "1.20.1", "26.4").convert(files, report);

        assertEquals("example:stripes", Converter.json(files.get("data/example/recipe/trim.json")).get("pattern").getAsString());
        assertTrue(report.blockers.isEmpty(), () -> report.blockers.toString());
    }

    @Test
    void absentLibraryParentsDoNotHideMissingGameMembers() {
        ClassInfo registry = new ClassInfo("net/minecraft/class_1", 1537, "java/lang/Object", List.of("absent/Library"));
        ClassInfo mine = new ClassInfo("m/Mine", 1, "absent/OtherMod", List.of());
        Universe u = new Universe(List.of(Map.of(registry.name, registry, mine.name, mine)));
        assertTrue(u.method(registry.name, "method_5()V").missing());
        assertFalse(u.method(registry.name, "keys()V").missing(), "the library could declare this one");
        assertFalse(u.method("m/Mine", "method_5()V").missing(), "the other mod could");
    }
}
