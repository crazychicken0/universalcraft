package dev.universalcraft.installer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerInstallerTest {
    @TempDir Path dir;

    private static final byte[] LOADER = "the loader".getBytes();
    private static final byte[] LIBRARY = "a library".getBytes();
    private static final byte[] GSON = "gson".getBytes();
    private static final String GSON_PATH = "com/google/code/gson/gson/2.13.2/gson-2.13.2.jar";

    private final Map<String, byte[]> web = new LinkedHashMap<>();
    private final List<String> asked = new ArrayList<>();

    private final ServerInstaller.Source source = url -> {
        asked.add(url);
        byte[] content = web.get(url);
        if (content == null) throw new IOException(url + " answered 404");
        return new ByteArrayInputStream(content);
    };

    private final Installer.Info info = new Installer.Info("0.5.0", "26.4", "2026-12-27T00:00:00+00:00", List.<String[]>of(
            new String[] {"net.fabricmc:fabric-loader:0.20.1", "https://maven/", ServerInstaller.hash("SHA-256", LIBRARY)}));

    private static byte[] serverJar() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            z.putNextEntry(new ZipEntry("META-INF/libraries.list"));
            z.write((ServerInstaller.hash("SHA-256", GSON) + "\tcom.google.code.gson:gson:2.13.2\t" + GSON_PATH + "\n").getBytes(StandardCharsets.UTF_8));
            z.putNextEntry(new ZipEntry("META-INF/libraries/" + GSON_PATH));
            z.write(GSON);
        }
        return out.toByteArray();
    }

    private void publish(byte[] server, byte[] library) {
        byte[] version = ("{\"downloads\":{\"server\":{\"url\":\"https://mojang/server.jar\",\"sha1\":\"" + ServerInstaller.hash("SHA-1", server)
                + "\",\"size\":" + server.length + "}}}").getBytes(StandardCharsets.UTF_8);
        web.put(ServerInstaller.MANIFEST, ("{\"versions\":[{\"id\":\"26.4\",\"url\":\"https://mojang/26.4.json\",\"sha1\":\""
                + ServerInstaller.hash("SHA-1", version) + "\"}]}").getBytes(StandardCharsets.UTF_8));
        web.put("https://mojang/26.4.json", version);
        web.put("https://mojang/server.jar", server);
        web.put("https://maven/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar", library);
    }

    private String install(Path folder) throws IOException {
        return ServerInstaller.install(folder, info, LOADER, source, line -> { });
    }

    @Test
    void anEmptyFolderBecomesAServerWithoutAnAcceptedEula() throws IOException {
        publish(serverJar(), LIBRARY);
        Path server = dir.resolve("server");
        String said = install(server);

        assertArrayEquals(LOADER, Files.readAllBytes(server.resolve("libraries/" + info.libraryPath())));
        assertArrayEquals(LIBRARY, Files.readAllBytes(server.resolve("libraries/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar")));
        assertArrayEquals(GSON, Files.readAllBytes(server.resolve("libraries/" + GSON_PATH)));
        assertArrayEquals(web.get("https://mojang/server.jar"), Files.readAllBytes(server.resolve("minecraft-server-26.4.jar")));
        assertTrue(Files.isDirectory(server.resolve("mods")));
        for (String script : List.of("start.bat", "start.sh")) {
            String text = Files.readString(server.resolve(script));
            assertTrue(text.contains("-Duc.server=minecraft-server-26.4.jar"), text);
            assertTrue(text.contains("dev.universalcraft.loader.Main nogui"), text);
            assertTrue(text.contains("libraries/" + info.libraryPath()) && text.contains("libraries/" + GSON_PATH), text);
        }
        assertFalse(Files.exists(server.resolve("eula.txt")), "the EULA is the owner's to accept");
        assertTrue(said.contains("eula=true"), said);
    }

    @Test
    void aSecondRunKeepsTheOwnersFilesAndDownloadsNoJarAgain() throws IOException {
        publish(serverJar(), LIBRARY);
        Path server = dir.resolve("server");
        install(server);
        Files.writeString(server.resolve(ServerInstaller.OPTIONS_FILE), "-Xmx6G\n");
        Files.writeString(server.resolve("server.properties"), "motd=mine\n");
        Files.writeString(server.resolve("mods/some.jar"), "a mod");
        asked.clear();
        install(server);
        assertEquals("-Xmx6G\n", Files.readString(server.resolve(ServerInstaller.OPTIONS_FILE)));
        assertEquals("motd=mine\n", Files.readString(server.resolve("server.properties")));
        assertEquals("a mod", Files.readString(server.resolve("mods/some.jar")));
        assertFalse(asked.stream().anyMatch(u -> u.endsWith(".jar")), asked.toString());
    }

    @Test
    void aWrongDownloadIsRefused() throws IOException {
        publish(serverJar(), "something else".getBytes());
        Path server = dir.resolve("server");
        assertThrows(IOException.class, () -> install(server));
        assertFalse(Files.exists(server.resolve("libraries/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar")));
        assertFalse(Files.exists(server.resolve("start.bat")));

        publish(serverJar(), LIBRARY);
        web.put("https://mojang/server.jar", "not the server".getBytes());
        assertThrows(IOException.class, () -> install(server));
        assertFalse(Files.exists(server.resolve("minecraft-server-26.4.jar")));
    }
}
