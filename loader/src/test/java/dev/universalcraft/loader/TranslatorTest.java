package dev.universalcraft.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void missingNeoforgeMessageNamesModsAndLocations() {
        Path cli = dir.resolve("cli/uc-cli.jar");
        Path cache = dir.resolve("cache");
        String msg = Translator.missingNeoforgeMessage(List.of("create-1.21.1-6.0.10.jar", "other.jar"), cli, cache);
        assertTrue(msg.contains("neoforge.jar"), msg);
        assertTrue(msg.contains("create-1.21.1-6.0.10.jar"), msg);
        assertTrue(msg.contains("other.jar"), msg);
        assertTrue(msg.contains("uc-cli.jar"), msg);
        assertTrue(msg.contains("-Duc.neoforge"), msg);
    }
}
