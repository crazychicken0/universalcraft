package dev.universalcraft.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayloadTest {
    @TempDir Path dir;

    private static String sha(String s) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    }

    /** A class path holding a payload: each file is {path, content, hash to list}. */
    private URLClassLoader jar(String... files) throws IOException {
        Path root = Files.createTempDirectory(dir, "cp");
        StringBuilder index = new StringBuilder();
        for (int i = 0; i < files.length; i += 3) {
            Path f = root.resolve(Payload.ROOT + files[i]);
            Files.createDirectories(f.getParent());
            Files.writeString(f, files[i + 1]);
            index.append(files[i + 2]).append('\t').append(files[i]).append('\n');
        }
        Files.createDirectories(root.resolve(Payload.ROOT));
        Files.writeString(root.resolve(Payload.ROOT + "index.txt"), index.toString());
        return new URLClassLoader(new URL[] {root.toUri().toURL()}, null);
    }

    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> s = Files.list(folder)) {
            return s.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void unpacksOnceRepairsAndDropsOldJars() throws Exception {
        Path home = dir.resolve("home");
        try (URLClassLoader cp = jar("26.4/uc-cli.jar", "cli", sha("cli"), "26.4/mods/a.jar", "mod a", sha("mod a"))) {
            List<Payload.Entry> entries = Payload.index(cp);
            assertEquals(2, entries.size());
            assertEquals(2, Payload.unpack(cp, entries, home));
            assertEquals("mod a", Files.readString(home.resolve("26.4/mods/a.jar")));
            assertEquals(0, Payload.unpack(cp, entries, home), "second start writes nothing");

            Files.writeString(home.resolve("26.4/uc-cli.jar"), "damaged");
            Files.writeString(home.resolve("26.4/mods/old.jar"), "of an earlier build");
            assertEquals(1, Payload.unpack(cp, entries, home));
            assertEquals("cli", Files.readString(home.resolve("26.4/uc-cli.jar")));
            assertEquals(List.of("a.jar"), names(home.resolve("26.4/mods")));
        }
    }

    @Test
    void aWrongHashLeavesNoFile() throws Exception {
        Path home = dir.resolve("home");
        try (URLClassLoader cp = jar("26.4/uc-cli.jar", "cli", sha("something else"))) {
            List<Payload.Entry> entries = Payload.index(cp);
            assertThrows(IOException.class, () -> Payload.unpack(cp, entries, home));
            assertFalse(Files.exists(home.resolve("26.4/uc-cli.jar")));
            assertEquals(List.of(), names(home.resolve("26.4")), "and no part file");
        }
    }

    @Test
    void refusesPathsOutsideItsFolderAndKnowsWhenThereIsNothing() throws Exception {
        try (URLClassLoader cp = jar("26.4/x", "x", sha("x"))) {
            Path list = Path.of(cp.getURLs()[0].toURI()).resolve(Payload.ROOT + "index.txt");
            Files.writeString(list, sha("x") + "\t../x\n");
            assertThrows(IOException.class, () -> Payload.index(cp));
        }
        try (URLClassLoader empty = new URLClassLoader(new URL[0], null)) {
            assertTrue(Payload.index(empty).isEmpty());
        }
    }
}
