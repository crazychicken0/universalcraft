package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Jars that Java's ZipFile reads but its stream reader does not, as other zip writers make them. */
class UnzipTest {
    /**
     * A jar with stored entries that give their size in a data descriptor after the data, as .NET's zip does when it
     * writes to a stream. Java's ZipOutputStream cannot write such an entry, so the bytes are laid out here.
     */
    private static byte[] storedWithDescriptors(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(), central = new ByteArrayOutputStream();
        for (var f : files.entrySet()) {
            byte[] name = f.getKey().getBytes(StandardCharsets.UTF_8), data = f.getValue();
            CRC32 crc = new CRC32();
            crc.update(data);
            int at = out.size(), sum = (int) crc.getValue();
            out.write(le(30).putInt(0x04034b50).putShort((short) 20).putShort((short) 8).putShort((short) 0)
                    .putInt(0).putInt(0).putInt(0).putInt(0).putShort((short) name.length).putShort((short) 0).array());
            out.write(name);
            out.write(data);
            out.write(le(16).putInt(0x08074b50).putInt(sum).putInt(data.length).putInt(data.length).array());
            central.write(le(46).putInt(0x02014b50).putShort((short) 20).putShort((short) 20).putShort((short) 8).putShort((short) 0)
                    .putInt(0).putInt(sum).putInt(data.length).putInt(data.length).putShort((short) name.length)
                    .putShort((short) 0).putShort((short) 0).putShort((short) 0).putShort((short) 0).putInt(0).putInt(at).array());
            central.write(name);
        }
        int start = out.size();
        out.write(central.toByteArray());
        out.write(le(22).putInt(0x06054b50).putShort((short) 0).putShort((short) 0).putShort((short) files.size())
                .putShort((short) files.size()).putInt(central.size()).putInt(start).putShort((short) 0).array());
        return out.toByteArray();
    }

    private static ByteBuffer le(int n) {
        return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static Map<String, byte[]> files(String... namesAndTexts) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (int i = 0; i < namesAndTexts.length; i += 2) out.put(namesAndTexts[i], namesAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
        return out;
    }

    @Test
    void readsStoredEntriesWithDataDescriptorsAndBackslashNames() throws IOException {
        byte[] jar = storedWithDescriptors(files("META-INF\\mods.toml", "toml", "a/b.txt", "b"));
        // What the stream reader, used before, makes of it.
        assertThrows(ZipException.class, () -> new ZipInputStream(new ByteArrayInputStream(jar)).getNextEntry());
        Map<String, byte[]> read = Game.unzip(jar);
        assertEquals(List.of("META-INF/mods.toml", "a/b.txt"), List.copyOf(read.keySet()));
        assertArrayEquals("toml".getBytes(StandardCharsets.UTF_8), read.get("META-INF/mods.toml"));
    }

    @Test
    void readsAJarWithBytesInFrontOfIt() throws IOException {
        byte[] jar = storedWithDescriptors(files("x", "y"));
        byte[] prefixed = new byte[jar.length + 7];
        System.arraycopy(jar, 0, prefixed, 7, jar.length);
        assertEquals(Set.of("x"), Game.unzip(prefixed).keySet());
    }

    @Test
    void refusesEntriesThatPointOutside() throws IOException {
        byte[] jar = storedWithDescriptors(files("../evil", "1", "a/../../evil", "2", "/evil", "3", "c:\\evil", "4",
                "..\\evil", "5", "fine..name/x", "6"));
        assertEquals(Set.of("fine..name/x"), Game.unzip(jar).keySet());
    }

    @Test
    void anUnreadableJarIsNamedAndTheOthersStillLoad() throws IOException {
        String games = System.getProperty("universalcraft.games"); // the game files, -Pgames=<folder>
        org.junit.jupiter.api.Assumptions.assumeTrue(games != null, "no game files given");
        Map<String, byte[]> jars = new LinkedHashMap<>();
        jars.put("broken.jar", "not a zip at all".getBytes(StandardCharsets.UTF_8));
        jars.put("other.jar", storedWithDescriptors(files("mcmod.info", "[]")));
        Converter converter = new Converter(Converter.BUILT_FOR, Path.of(games), Set.of(), List.of("junk".getBytes(StandardCharsets.UTF_8)));
        Map<String, Converter.Result> results = converter.convertAll(jars, f -> false);
        assertNull(results.get("broken.jar").jar());
        assertTrue(results.get("broken.jar").report().toString().contains("broken.jar is not a jar that can be read"),
                results.get("broken.jar").report().toString());
        assertTrue(results.get("other.jar").report().toString().contains("1.12 and older"), results.get("other.jar").report().toString());
    }
}
