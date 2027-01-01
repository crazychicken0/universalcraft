package dev.universalcraft.loader;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslatorTest {
    @TempDir Path dir;

    @Test
    void findsNeoforgeBesideCliOrInCache() throws IOException {
        Path cliDir = Files.createDirectories(dir.resolve("cli"));
        Path cli = cliDir.resolve("uc-cli.jar");
        Path cache = Files.createDirectories(dir.resolve("cache"));
        assertNull(Translator.findNeoforge(cli, cache, null));

        Path cached = Files.writeString(cache.resolve("neoforge.jar"), "cached");
        assertEquals(cached, Translator.findNeoforge(cli, cache, null));

        Path beside = Files.writeString(cliDir.resolve("neoforge.jar"), "beside");
        assertEquals(beside, Translator.findNeoforge(cli, cache, null));

        Path explicit = Files.writeString(dir.resolve("custom-neo.jar"), "explicit");
        assertEquals(explicit, Translator.findNeoforge(cli, cache, explicit.toString()));
    }

    @Test
    void downloadsNeoForgeOnlyWhenANeoForgeModNeedsItAndChecksTheHash() throws Exception {
        byte[] data = "neo-download-test".getBytes(StandardCharsets.UTF_8);
        String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/neoforge.jar", exchange -> {
            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });
        server.start();
        try {
            Path cli = dir.resolve("cli/uc-cli.jar");
            Path cache = Files.createDirectories(dir.resolve("cache"));
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/neoforge.jar";
            Translator.Raw neo = new Translator.Raw(dir.resolve("create.jar"), "a", new ModJar("create.jar", Set.of("create"), "NeoForge", "1.21.1"));
            Translator.Raw fabric = new Translator.Raw(dir.resolve("other.jar"), "b", new ModJar("other.jar", Set.of("other"), "Fabric", "1.21.1"));

            assertNull(Translator.ensureNeoforge(List.of(fabric), cli, cache, "1.21.1", "21.1.219", url, sha));
            assertFalse(Files.exists(cache.resolve("neoforge.jar")));

            assertNull(Translator.ensureNeoforge(List.of(neo), cli, cache, "1.21.1", "21.1.219", url, "00"));
            assertFalse(Files.exists(cache.resolve("neoforge.jar")), "a bad checksum must not leave a file in the cache");

            Path got = Translator.ensureNeoforge(List.of(neo), cli, cache, "1.21.1", "21.1.219", url, sha);
            assertEquals(cache.resolve("neoforge.jar"), got);
            assertArrayEquals(data, Files.readAllBytes(got));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void missingNeoforgeMessageNamesModsAndLocations() {
        Path cli = dir.resolve("cli/uc-cli.jar");
        Path cache = dir.resolve("cache");
        String msg = Translator.missingNeoforgeMessage(List.of("create-1.21.1-6.0.10.jar", "other.jar"), cli, cache);
        assertTrue(msg.contains("neoforge.jar"), msg);
        assertTrue(msg.contains("create-1.21.1-6.0.10.jar"), msg);
        assertTrue(msg.contains("other.jar"), msg);
        assertTrue(msg.contains("may be missing parts"), msg);
        assertFalse(msg.contains("Skipping"), msg);
        assertTrue(msg.contains("uc-cli.jar"), msg);
        assertTrue(msg.contains("-Duc.neoforge"), msg);
    }

    @Test
    void missingNeoforgeNeverDropsModsAndWarnsOnlyTroubledNeoforgeMods() {
        Path cli = dir.resolve("cli/uc-cli.jar");
        Path cache = dir.resolve("cache");

        Translator.Raw cleanNeo = new Translator.Raw(dir.resolve("clean-neo.jar"), "a", new ModJar("clean-neo.jar", Set.of("clean"), "NeoForge", "1.21.1"));
        cleanNeo.verdict = Verdict.parse(List.of("mod\tclean\tClean Neo", "problems\t0", "canLoad\ttrue"));

        Translator.Raw troubledNeo = new Translator.Raw(dir.resolve("bad-neo.jar"), "b", new ModJar("bad-neo.jar", Set.of("bad"), "NeoForge", "1.21.1"));
        troubledNeo.verdict = Verdict.parse(List.of("mod\tbad\tBad Neo", "problems\t3", "canLoad\ttrue"));

        Translator.Raw troubledForge = new Translator.Raw(dir.resolve("old-forge.jar"), "c", new ModJar("old-forge.jar", Set.of("old"), "Forge", "1.12.2"));
        troubledForge.verdict = Verdict.parse(List.of("mod\told\tOld Forge", "problems\t2", "canLoad\ttrue"));

        List<Translator.Raw> raw = new ArrayList<>(List.of(cleanNeo, troubledNeo, troubledForge));
        String warn = Translator.missingNeoforgeWarnings(raw, null, cli, cache);

        assertEquals(3, raw.size(), "no mod may be dropped when optional neoforge.jar is missing");
        assertTrue(warn != null && warn.contains("bad-neo.jar") && warn.contains("may be missing parts"), String.valueOf(warn));
        assertFalse(warn.contains("clean-neo.jar"), warn);
        assertFalse(warn.contains("old-forge.jar"), warn);
        assertTrue(cleanNeo.verdict.warnings.isEmpty());
        assertEquals(1, troubledNeo.verdict.warnings.size());
        assertTrue(troubledNeo.verdict.warnings.get(0).contains("bad-neo.jar"));
        assertTrue(troubledForge.verdict.warnings.isEmpty());

        assertNull(Translator.missingNeoforgeWarnings(List.of(cleanNeo), null, cli, cache));
        assertNull(Translator.missingNeoforgeWarnings(raw, dir.resolve("neoforge.jar"), cli, cache));
    }

    @Test
    void setHashChangesWhenNeoforgeAppearsChangesOrDisappears() throws IOException {
        List<String> mods = List.of("modhash");
        String none = Translator.setHash("uc1", "26.4", mods, null);

        Path neo = Files.writeString(dir.resolve("neoforge.jar"), "v1");
        String v1 = Translator.setHash("uc1", "26.4", mods, neo);
        assertNotEquals(none, v1);

        Files.writeString(neo, "v2");
        String v2 = Translator.setHash("uc1", "26.4", mods, neo);
        assertNotEquals(v1, v2);

        Files.delete(neo);
        String gone = Translator.setHash("uc1", "26.4", mods, neo);
        assertEquals(none, gone);
    }
}
