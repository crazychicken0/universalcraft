package dev.universalcraft.installer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstallerTest {
    @TempDir Path dir;

    private static final Installer.Info INFO = new Installer.Info("0.5.0", "26.4", "2026-12-27T00:00:00+00:00",
            List.<String[]>of(new String[] {"net.fabricmc:fabric-loader:0.20.1", "https://maven.fabricmc.net/"}));
    private static final byte[] LOADER = "the loader".getBytes();

    private static final String EXISTING = """
            {
              "profiles": {
                "mine": { "name": "My <world> & more", "type": "custom", "lastVersionId": "1.20.1", "javaArgs": "-Xmx4G" },
                "latest": { "name": "", "type": "latest-release", "lastVersionId": "latest-release" }
              },
              "settings": { "keepLauncherOpen": false, "crashAssistance": true, "nothing": null },
              "version": 3,
              "big": 12345678901234567
            }
            """;

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> s = Files.walk(folder)) {
            return s.filter(Files::isRegularFile).map(p -> folder.relativize(p).toString().replace('\\', '/')).sorted().toList();
        }
    }

    private Path launcher(String profiles) throws IOException {
        Path mc = Files.createDirectories(dir.resolve("mc"));
        Files.writeString(mc.resolve("launcher_profiles.json"), profiles);
        Files.writeString(mc.resolve("launcher_accounts.json"), "not even json");
        return mc;
    }

    @Test
    void theVersionFileInheritsTheGameAndNamesTheLoaderByHash() {
        JsonObject v = Installer.versionFile(INFO, LOADER);
        assertEquals("universalcraft-0.5.0-26.4", v.get("id").getAsString());
        assertEquals("26.4", v.get("inheritsFrom").getAsString());
        assertEquals("dev.universalcraft.loader.Main", v.get("mainClass").getAsString());
        JsonArray libs = v.getAsJsonArray("libraries");
        assertEquals(2, libs.size());
        JsonObject artifact = libs.get(0).getAsJsonObject().getAsJsonObject("downloads").getAsJsonObject("artifact");
        assertEquals("dev/universalcraft/universalcraft-loader-mc26.4/0.5.0/universalcraft-loader-mc26.4-0.5.0.jar", artifact.get("path").getAsString());
        assertEquals("", artifact.get("url").getAsString());
        assertEquals(10, artifact.get("size").getAsInt());
        assertEquals("75a5421b95ae5380f9b7f1a1a3f6f3d5c8f0b8aa".length(), artifact.get("sha1").getAsString().length());
        assertEquals("https://maven.fabricmc.net/", libs.get(1).getAsJsonObject().get("url").getAsString());
    }

    @Test
    void bothWaysToInstallCarryTheStackOption() throws IOException {
        JsonArray jvm = Installer.versionFile(INFO, LOADER).getAsJsonObject("arguments").getAsJsonArray("jvm");
        assertEquals(JsonParser.parseString("""
                [{ "rules": [{ "action": "allow", "os": { "name": "windows" } }], "value": "-XX:StackShadowPages=38" }]"""), jvm);
        String prism = Files.readString(Path.of("src/prism/patches/dev.universalcraft.loader.json"))
                .replace("${libraries}", "{}");
        assertEquals(Installer.STACK_OPTION, JsonParser.parseString(prism).getAsJsonObject().getAsJsonArray("+jvmArgs").get(0).getAsString());
    }

    @Test
    void addsOneProfileAndKeepsEverythingElse()throws IOException {
        Path mc = launcher(EXISTING);
        Installer.Result r = Installer.install(mc, null, INFO, LOADER);

        JsonObject before = JsonParser.parseString(EXISTING).getAsJsonObject(), after = json(mc.resolve("launcher_profiles.json"));
        JsonObject added = after.getAsJsonObject("profiles").remove("universalcraft-26.4").getAsJsonObject();
        assertEquals(before, after, "everything but the new profile is as it was");
        assertTrue(Files.readString(mc.resolve("launcher_profiles.json")).contains("My <world> & more"), "no HTML escaping");
        assertTrue(Files.readString(mc.resolve("launcher_profiles.json")).contains("12345678901234567"), "numbers as written");
        assertEquals("universalcraft-0.5.0-26.4", added.get("lastVersionId").getAsString());
        assertEquals(mc.resolve("universalcraft-game").toString(), added.get("gameDir").getAsString());
        assertTrue(Files.isDirectory(mc.resolve("universalcraft-game/mods")));
        assertArrayEquals(LOADER, Files.readAllBytes(mc.resolve("libraries/" + INFO.libraryPath())));
        assertTrue(Files.isRegularFile(mc.resolve("versions/universalcraft-0.5.0-26.4/universalcraft-0.5.0-26.4.json")));
        assertEquals(1, r.backups().size());
        assertEquals(EXISTING, Files.readString(r.backups().get(0)), "the backup is the file as it was");
        assertEquals("not even json", Files.readString(mc.resolve("launcher_accounts.json")));
    }

    @Test
    void aSecondRunChangesNothingAndKeepsThePlayersSettings() throws IOException {
        Path mc = launcher(EXISTING);
        Installer.install(mc, null, INFO, LOADER);
        Path profiles = mc.resolve("launcher_profiles.json");
        JsonObject root = json(profiles);
        root.getAsJsonObject("profiles").getAsJsonObject("universalcraft-26.4").addProperty("javaArgs", "-Xmx6G");
        Files.writeString(profiles, root.toString());
        String edited = Files.readString(profiles);
        List<String> files = names(mc);

        Installer.Result again = Installer.install(mc, null, INFO, LOADER);
        assertTrue(again.profilesChanged().isEmpty());
        assertEquals(edited, Files.readString(profiles));
        assertEquals(files, names(mc), "no new backup, no part files");

        // a newer loader moves the profile to its version and keeps the rest
        Installer.Info newer = new Installer.Info("0.6.0", "26.4", INFO.released(), INFO.libraries());
        Installer.install(mc, null, newer, LOADER);
        JsonObject p = json(profiles).getAsJsonObject("profiles").getAsJsonObject("universalcraft-26.4");
        assertEquals("universalcraft-0.6.0-26.4", p.get("lastVersionId").getAsString());
        assertEquals("-Xmx6G", p.get("javaArgs").getAsString());
    }

    @Test
    void anUnreadableProfileFileStopsEverything() throws IOException {
        for (String bad : List.of("{ \"profiles\": {", "", "[]", "{} {}", "{ profiles: {} }", "{ \"profiles\": [] }")) {
            Path mc = launcher(EXISTING);
            // the second file is the bad one: the first must not be written either
            Files.writeString(mc.resolve("launcher_profiles_microsoft_store.json"), bad);
            List<String> files = names(mc);
            assertThrows(IOException.class, () -> Installer.install(mc, null, INFO, LOADER), bad);
            assertEquals(files, names(mc), bad);
            assertEquals(EXISTING, Files.readString(mc.resolve("launcher_profiles.json")));
            assertFalse(Files.exists(mc.resolve("libraries")));
        }
    }

    @Test
    void bothProfileFilesGetTheProfileAndAGameFolderCanBeChosen() throws IOException {
        Path mc = launcher(EXISTING);
        Files.writeString(mc.resolve("launcher_profiles_microsoft_store.json"), "{}");
        Path game = dir.resolve("elsewhere");
        Installer.Result r = Installer.install(mc, game, INFO, LOADER);
        assertEquals(2, r.profilesChanged().size());
        assertEquals(game.toString(), json(mc.resolve("launcher_profiles_microsoft_store.json"))
                .getAsJsonObject("profiles").getAsJsonObject("universalcraft-26.4").get("gameDir").getAsString());
        assertTrue(Files.isDirectory(game.resolve("mods")));
    }

    @Test
    void withoutALauncherNothingIsWritten() throws IOException {
        Path mc = Files.createDirectories(dir.resolve("empty"));
        assertThrows(IOException.class, () -> Installer.install(mc, null, INFO, LOADER));
        assertThrows(IOException.class, () -> Installer.install(dir.resolve("missing"), null, INFO, LOADER));
        assertEquals(List.of(), names(mc));
    }
}
