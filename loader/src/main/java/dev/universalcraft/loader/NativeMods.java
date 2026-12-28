package dev.universalcraft.loader;

import dev.universalcraft.nativemod.NativeJar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Mods written for UniversalCraft need no conversion: the Fabric layer gets a copy of each with a generated
 * {@code fabric.mod.json}, kept in {@code .universalcraft/cache/native}.
 */
final class NativeMods {
    private NativeMods() { }

    static void run(Path gameDir) throws IOException {
        Path mods = gameDir.resolve("mods");
        if (!Files.isDirectory(mods)) return;
        List<Path> jars;
        try (Stream<Path> s = Files.list(mods)) { jars = s.filter(p -> p.toString().endsWith(".jar")).sorted().toList(); }
        Set<String> fabric = fabricIds(jars);
        NativeJar.Scan scan = NativeJar.scan(jars, fabric::contains, line -> Main.error("native: " + line), line -> Main.log("native: " + line));
        if (scan.mods().isEmpty()) return;
        Path cache = Files.createDirectories(gameDir.resolve(System.getProperty("uc.cache", ".universalcraft/cache")).toAbsolutePath().resolve("native"));
        for (NativeJar.Mod mod : scan.mods()) {
            String print = NativeJar.fingerprint(Files.readAllBytes(mod.file()));
            Path copy = cache.resolve(print.replace(':', '-') + ".jar");
            try {
                if (!Files.isRegularFile(copy)) {
                    Path part = cache.resolve(copy.getFileName() + ".part");
                    Files.write(part, NativeJar.copy(mod));
                    Files.move(part, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                Main.addSharedMod(copy);
                Main.log("native: " + mod.file().getFileName() + " is " + mod.info().id() + " " + mod.info().version());
            } catch (IOException e) {
                Main.error("native: " + mod.file().getFileName() + " could not be prepared, NOT loaded: " + e);
            }
        }
    }

    /** The ids of the Fabric mods in mods/, which a UniversalCraft mod may not take. */
    private static Set<String> fabricIds(List<Path> jars) {
        Set<String> ids = new HashSet<>();
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                ZipEntry e = zip.getEntry("fabric.mod.json");
                if (e == null) continue;
                String text = new String(zip.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8);
                Matcher m = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(text);
                if (m.find()) ids.add(m.group(1));
            } catch (IOException ignored) { // ModScan reports it
            }
        }
        return ids;
    }
}