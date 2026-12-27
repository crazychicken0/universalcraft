package dev.universalcraft.nativemod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeJarTest {
    @TempDir
    Path dir;

    private Path jar(String name, Map<String, String> files) throws IOException {
        Path p = dir.resolve(name);
        try (OutputStream out = Files.newOutputStream(p); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var e : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return p;
    }

    private static String info(String id) {
        return "{\"schema\": 1, \"id\": \"" + id + "\", \"version\": \"2.0\", \"main\": \"a.B\", \"depends\": {\"x\": \">=1\"}}";
    }

    private static Map<String, String> unzip(byte[] jar) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) out.put(e.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
        }
        return out;
    }

    @Test
    void theGeneratedFile() throws IOException {
        Path p = jar("m.jar", Map.of("universalcraft.mod.json", info("m_one"), "a/B.class", "code"));
        NativeJar.Scan scan = NativeJar.scan(List.of(p), id -> false, s -> { throw new AssertionError(s); }, s -> { });
        byte[] copy = NativeJar.copy(scan.mods().get(0));
        Map<String, String> files = unzip(copy);
        assertEquals("code", files.get("a/B.class"));
        assertEquals(info("m_one"), files.get("universalcraft.mod.json"));
        JsonObject o = JsonParser.parseString(files.get("fabric.mod.json")).getAsJsonObject();
        assertEquals(1, o.get("schemaVersion").getAsInt());
        assertEquals("m_one", o.get("id").getAsString());
        assertEquals("2.0", o.get("version").getAsString());
        assertEquals("m_one", o.get("name").getAsString());
        assertEquals("*", o.getAsJsonObject("depends").get("universalcraft").getAsString());
        assertEquals(1, o.getAsJsonObject("depends").size());
        JsonObject start = o.getAsJsonObject("custom").getAsJsonObject(NativeJar.CUSTOM);
        assertEquals("a.B", start.get("main").getAsString());
        assertEquals("m.jar", start.get("file").getAsString());
        assertEquals(">=1", start.getAsJsonObject("depends").get("x").getAsString());
        assertEquals(NativeJar.fingerprint(Files.readAllBytes(p)), o.getAsJsonObject("custom").get("universalcraft:source").getAsString());
        assertArrayEquals(copy, NativeJar.copy(scan.mods().get(0)), "the same jar gives the same copy");
    }

    @Test
    void modelFilesForTexturesUnlessTheModHasItsOwn() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("assets/m/textures/block/lamp.png", new byte[0]);
        files.put("assets/m/textures/item/gem.png", new byte[0]);
        files.put("assets/m/textures/block/door.png", new byte[0]);
        files.put("assets/m/textures/item/door.png", new byte[0]);
        Map<String, byte[]> made = NativeJar.generate(files);
        assertTrue(made.keySet().containsAll(List.of("assets/m/blockstates/lamp.json", "assets/m/models/block/lamp.json", "assets/m/items/lamp.json",
                "assets/m/models/item/gem.json", "assets/m/items/gem.json", "assets/m/models/item/door.json", "assets/m/blockstates/door.json")), made.keySet().toString());
        assertEquals(9, made.size());
        assertTrue(new String(made.get("assets/m/items/lamp.json"), StandardCharsets.UTF_8).contains("\"m:block/lamp\""));
        assertTrue(new String(made.get("assets/m/items/door.json"), StandardCharsets.UTF_8).contains("\"m:item/door\""));
        made.values().forEach(b -> JsonParser.parseString(new String(b, StandardCharsets.UTF_8)));
    }

    @Test
    void eachBadJarGetsOneLineAndTheOthersGoOn() throws IOException {
        List<Path> jars = List.of(
                jar("a-bad.jar", Map.of("universalcraft.mod.json", "{nope")),
                jar("b-new.jar", Map.of("universalcraft.mod.json", "{\"schema\": 9}")),
                jar("c-good.jar", Map.of("universalcraft.mod.json", info("good"))),
                jar("d-again.jar", Map.of("universalcraft.mod.json", info("good"))),
                jar("e-taken.jar", Map.of("universalcraft.mod.json", info("installed"))),
                jar("f-fabric.jar", Map.of("universalcraft.mod.json", info("f"), "fabric.mod.json", "{}")),
                jar("g-forge.jar", Map.of("universalcraft.mod.json", info("g"), "META-INF/mods.toml", "")),
                jar("h-other.jar", Map.of("readme.txt", "")));
        List<String> errors = new ArrayList<>(), lines = new ArrayList<>();
        NativeJar.Scan scan = NativeJar.scan(jars, "installed"::equals, errors::add, lines::add);
        assertEquals(List.of("c-good.jar"), scan.mods().stream().map(m -> m.file().getFileName().toString()).toList());
        assertEquals(5, scan.handled().size());
        assertEquals(4, errors.size(), errors.toString());
        assertTrue(errors.get(0).startsWith("a-bad.jar: universalcraft.mod.json is not valid JSON"), errors.get(0));
        assertTrue(errors.get(1).startsWith("b-new.jar: ") && errors.get(1).contains("needs a newer UniversalCraft"), errors.get(1));
        assertTrue(errors.get(2).startsWith("d-again.jar: ") && errors.get(2).contains("c-good.jar"), errors.get(2));
        assertTrue(errors.get(3).startsWith("e-taken.jar: "), errors.get(3));
        assertTrue(errors.stream().noneMatch(e -> e.contains("\n")));
        assertTrue(lines.get(0).contains("fabric.mod.json is used"), lines.toString());
        assertTrue(lines.get(1).contains("META-INF/mods.toml is used"), lines.toString());
        assertFalse(scan.handled().contains(jars.get(5)));
    }
}
