package dev.universalcraft.loader;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The files the launcher does not supply: UniversalCraft's mod jar, Fabric API and the conversion CLI. They are taken
 * from the folder in uc.home ({@code <home>/<game version>/}); without uc.home they are unpacked from the loader jar
 * ({@link Payload}), so the player or server owner copies nothing into the game folder. A mod already in mods/ wins over
 * the bundled one (two copies would stop Fabric's resolution). A server whose loader jar carries nothing (a test build)
 * brings these files in mods/ itself.
 *
 * @param cli  the conversion CLI, or null to use uc.cli / uc-cli.jar next to the loader (test builds)
 * @param mods bundled jars to hand to the Fabric layer
 * @param fabricApi every Fabric API jar that will be loaded, for the converter's --with
 */
record ClientFiles(Path cli, List<Path> mods, List<Path> fabricApi) {
    static ClientFiles find(String version, Path gameDir, Path userMods, boolean required) throws IOException {
        String home = System.getProperty("uc.home");
        if (home == null && (required || !Payload.index(ClientFiles.class.getClassLoader()).isEmpty())) home = unpack(gameDir).toString();
        if (home == null) {
            // Such a server may have no Gson on the system class path: don't read the mods' ids.
            return new ClientFiles(null, List.of(), jars(userMods).stream().filter(p -> p.getFileName().toString().startsWith("fabric-api")).toList());
        }
        Map<String, Path> user = new LinkedHashMap<>();
        for (Path p : jars(userMods)) {
            String id = modId(p);
            if (id != null) user.putIfAbsent(id, p);
        }
        List<Path> add = new ArrayList<>(), api = new ArrayList<>();
        if (user.containsKey("fabric-api")) api.add(user.get("fabric-api"));

        Path dir = Paths.get(home).resolve(version).toAbsolutePath();
        if (!Files.isDirectory(dir)) throw Main.fail("this UniversalCraft loader has no build for Minecraft " + version + "; use the Minecraft version in the loader's name (missing folder " + dir + ")");
        Path cli = dir.resolve("uc-cli.jar");
        Set<String> found = new HashSet<>(user.keySet());
        for (Path p : jars(dir.resolve("mods"))) {
            String id = modId(p);
            if (id == null) throw Main.fail("not a readable mod jar: " + p);
            if (user.containsKey(id)) {
                Main.log("WARNING: using " + user.get(id).getFileName() + " from the instance's mods folder instead of the bundled " + p.getFileName());
                continue;
            }
            add.add(p);
            found.add(id);
            if (id.equals("fabric-api")) api.add(p);
        }
        for (String id : new String[] { "universalcraft", "fabric-api" }) {
            if (!found.contains(id)) throw Main.fail("missing jar: no " + id + " jar in " + dir.resolve("mods") + "; delete that folder and start again, or download the loader again");
        }
        return new ClientFiles(cli, add, api);
    }

    /** The loader's own copy of those files, in the game folder, written out of the loader jar when it is not there yet. */
    private static Path unpack(Path gameDir) throws IOException {
        ClassLoader own = ClientFiles.class.getClassLoader();
        List<Payload.Entry> entries = Payload.index(own);
        if (entries.isEmpty()) throw Main.fail("this loader jar is incomplete: it does not contain UniversalCraft's files; download the loader again");
        Path home = gameDir.resolve(".universalcraft").resolve("loader").resolve(Main.VERSION);
        int written = Payload.unpack(own, entries, home);
        Main.log("files: " + entries.size() + " bundled, " + written + " unpacked to " + home);
        return home;
    }

    private static List<Path> jars(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) { return s.filter(p -> p.toString().endsWith(".jar")).sorted().toList(); }
    }

    private static String modId(Path jar) {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            try (Reader r = new InputStreamReader(z.getInputStream(e), StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(r).getAsJsonObject().get("id").getAsString();
            }
        } catch (IOException | RuntimeException e) {
            return null; // Fabric reports unreadable mods itself
        }
    }
}
