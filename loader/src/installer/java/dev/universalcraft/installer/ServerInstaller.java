package dev.universalcraft.installer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Sets up a dedicated server in a folder: the loader jar (carried by the installer), the libraries it needs from
 * Fabric's Maven, Mojang's server jar, Gson taken out of that server jar, start scripts and an empty mods folder. Every
 * downloaded file is checked against a hash. It does not write eula.txt: accepting Minecraft's EULA is the owner's.
 * Running it again updates the loader, the libraries and the start scripts and leaves everything else alone.
 */
final class ServerInstaller {
    static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    static final String OPTIONS_FILE = "user_jvm_args.txt";
    private static final String OPTIONS = """
            # Options for Java, one per line. The installer never changes this file again.
            # Memory for the server:
            -Xmx2G
            # A server leaves out mods that have known problems and says so in the log. Remove the # to load them anyway
            # (parts of them may not work, and every player then has to load them too):
            #-Duc.loadAnyway=true
            """;

    /** Where the files come from; tests supply their own. */
    interface Source {
        InputStream open(String url) throws IOException;
    }

    static final Source WEB = url -> {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setConnectTimeout(30_000);
        c.setReadTimeout(60_000);
        c.setRequestProperty("User-Agent", "UniversalCraft-installer");
        if (c.getResponseCode() != 200) throw new IOException(url + " answered " + c.getResponseCode());
        return c.getInputStream();
    };

    private ServerInstaller() { }

    static String serverJar(String minecraft) { return "minecraft-server-" + minecraft + ".jar"; }

    /** @return what to tell the owner */
    static String install(Path folder, Installer.Info info, byte[] loader, Source source, Consumer<String> progress) throws IOException {
        folder = folder.toAbsolutePath().normalize();
        Files.createDirectories(folder);
        List<String> classPath = new ArrayList<>();

        Path own = folder.resolve("libraries").resolve(info.libraryPath());
        Files.createDirectories(own.getParent());
        if (!Files.isRegularFile(own) || !java.util.Arrays.equals(Files.readAllBytes(own), loader)) Files.write(own, loader);
        classPath.add("libraries/" + info.libraryPath());

        for (String[] l : info.libraries()) {
            String path = mavenPath(l[0]);
            if (l.length < 3) throw new IOException("this installer has no hash for " + l[0] + "; download it again");
            progress.accept("Library " + l[0]);
            fetch(source, l[1] + path, folder.resolve("libraries").resolve(path), "SHA-256", l[2], -1);
            classPath.add("libraries/" + path);
        }

        Path server = folder.resolve(serverJar(info.minecraft()));
        progress.accept("Minecraft " + info.minecraft() + " server from Mojang");
        downloadServer(source, info.minecraft(), server);
        classPath.add("libraries/" + gson(server, folder.resolve("libraries")));

        writeScripts(folder, classPath, serverJar(info.minecraft()));
        Path options = folder.resolve(OPTIONS_FILE);
        if (!Files.exists(options)) Files.writeString(options, OPTIONS);
        Files.createDirectories(folder.resolve("mods"));

        return "The server is set up in " + folder + "\n"
                + "Put mods in: " + folder.resolve("mods") + "\n"
                + "Start it with start.bat (Windows) or ./start.sh (Linux). It needs Java 25.\n"
                + "The first start stops and writes eula.txt: read Minecraft's EULA (https://aka.ms/MinecraftEULA) and,\n"
                + "if you accept it, set eula=true in that file and start again.";
    }

    /** {@code group:artifact:version} as the path in a Maven repository. */
    static String mavenPath(String name) {
        String[] p = name.split(":");
        return p[0].replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + p[1] + "-" + p[2] + ".jar";
    }

    /** Mojang's manifest names the version's file with its hash; that file names the server jar with its hash. */
    private static void downloadServer(Source source, String minecraft, Path to) throws IOException {
        JsonObject version = null;
        for (JsonElement e : json(read(source, MANIFEST)).getAsJsonArray("versions")) {
            if (e.getAsJsonObject().get("id").getAsString().equals(minecraft)) version = e.getAsJsonObject();
        }
        if (version == null) throw new IOException("Mojang's list has no Minecraft " + minecraft);
        String url = version.get("url").getAsString();
        byte[] details = read(source, url);
        if (!hash("SHA-1", details).equals(version.get("sha1").getAsString())) throw new IOException(url + " does not have the listed hash");
        JsonObject server = json(details).getAsJsonObject("downloads").getAsJsonObject("server");
        fetch(source, server.get("url").getAsString(), to, "SHA-1", server.get("sha1").getAsString(), server.get("size").getAsLong());
    }

    /**
     * The loader reads mods' files with Gson before the game starts. The server jar carries the same Gson the game uses,
     * so it is taken from there. Returns its path under libraries/.
     */
    private static String gson(Path serverJar, Path libraries) throws IOException {
        try (ZipFile z = new ZipFile(serverJar.toFile())) {
            ZipEntry list = z.getEntry("META-INF/libraries.list");
            if (list == null) throw new IOException(serverJar.getFileName() + " has no list of libraries");
            String text;
            try (InputStream in = z.getInputStream(list)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            for (String line : text.split("\\R")) {
                String[] f = line.split("\t");
                if (f.length != 3 || !f[1].startsWith("com.google.code.gson:gson:")) continue;
                if (f[2].contains("..")) throw new IOException("bad library path in " + serverJar.getFileName());
                ZipEntry e = z.getEntry("META-INF/libraries/" + f[2]);
                if (e == null) break;
                byte[] content;
                try (InputStream in = z.getInputStream(e)) {
                    content = in.readAllBytes();
                }
                if (!hash("SHA-256", content).equals(f[0])) throw new IOException("Gson in " + serverJar.getFileName() + " does not have the listed hash");
                Path to = libraries.resolve(f[2]);
                Files.createDirectories(to.getParent());
                Files.write(to, content);
                return f[2];
            }
            throw new IOException(serverJar.getFileName() + " does not contain Gson");
        }
    }

    private static void writeScripts(Path folder, List<String> classPath, String server) throws IOException {
        String main = "-Duc.server=" + server;
        Files.writeString(folder.resolve("start.bat"), String.join("\r\n",
                "@echo off",
                "rem Written by the UniversalCraft installer; Java options belong in " + OPTIONS_FILE + ".",
                "cd /d \"%~dp0\"",
                "if not defined JAVA set \"JAVA=java\"",
                "\"%JAVA%\" @" + OPTIONS_FILE + " " + main + " -cp \"" + String.join(";", classPath) + "\" " + Installer.MAIN_CLASS + " nogui %*",
                ""));
        Path sh = folder.resolve("start.sh");
        Files.writeString(sh, String.join("\n",
                "#!/bin/sh",
                "# Written by the UniversalCraft installer; Java options belong in " + OPTIONS_FILE + ".",
                "cd \"$(dirname \"$0\")\" || exit 1",
                "exec \"${JAVA:-java}\" @" + OPTIONS_FILE + " " + main + " -cp \"" + String.join(":", classPath) + "\" " + Installer.MAIN_CLASS + " nogui \"$@\"",
                ""));
        if (sh.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Set<PosixFilePermission> mode = Files.getPosixFilePermissions(sh);
            mode.add(PosixFilePermission.OWNER_EXECUTE);
            mode.add(PosixFilePermission.GROUP_EXECUTE);
            Files.setPosixFilePermissions(sh, mode);
        }
    }

    /** Downloads to a temporary name and moves it into place once the hash (and size) are right. */
    private static void fetch(Source source, String url, Path to, String algorithm, String expected, long size) throws IOException {
        if (Files.isRegularFile(to) && hash(algorithm, Files.readAllBytes(to)).equals(expected)) return;
        Files.createDirectories(to.getParent());
        Path part = Files.createTempFile(to.getParent(), "uc-", ".part");
        try {
            try (InputStream in = source.open(url)) {
                Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
            }
            if (size >= 0 && Files.size(part) != size || !hash(algorithm, Files.readAllBytes(part)).equals(expected)) {
                throw new IOException("the download of " + url + " does not have the expected hash; try again");
            }
            try {
                Files.move(part, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(part);
        }
    }

    private static byte[] read(Source source, String url) throws IOException {
        try (InputStream in = source.open(url)) {
            return in.readAllBytes();
        }
    }

    private static JsonObject json(byte[] content) throws IOException {
        try {
            return JsonParser.parseString(new String(content, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Mojang's answer is not readable: " + e.getMessage(), e);
        }
    }

    static String hash(String algorithm, byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
