package dev.universalcraft.loader;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * Says what each jar in mods/ is. Fabric-format jars (Fabric mods and mods UC converted ahead of time) are loaded by
 * the Fabric layer, Forge and NeoForge jars are converted first; Quilt mods and server plugins are not supported.
 */
final class ModScan {
    static void report(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return;
        List<Path> jars;
        try (Stream<Path> s = Files.list(dir)) { jars = s.filter(p -> p.toString().endsWith(".jar")).sorted().toList(); }
        int fabric = 0;
        for (Path p : jars) {
            String kind;
            try (ZipFile z = new ZipFile(p.toFile())) {
                if (z.getEntry("fabric.mod.json") != null) { fabric++; continue; }
                else if (z.getEntry("universalcraft.mod.json") != null && ModJar.entry(z, "META-INF/neoforge.mods.toml") == null
                        && ModJar.entry(z, "META-INF/mods.toml") == null && z.getEntry("mcmod.info") == null) kind = "UniversalCraft mod (see native: lines)";
                else if (z.getEntry("quilt.mod.json") != null) kind = "Quilt mod: not supported, NOT loaded";
                else if (ModJar.entry(z, "META-INF/neoforge.mods.toml") != null) kind = "NeoForge mod: converted at start (see translate: lines)";
                else if (ModJar.entry(z, "META-INF/mods.toml") != null) kind = "Forge mod: converted at start (see translate: lines)";
                else if (z.getEntry("mcmod.info") != null) kind = "Legacy Forge mod: converted at start (see translate: lines)";
                else if (z.getEntry("paper-plugin.yml") != null || z.getEntry("plugin.yml") != null) kind = "Bukkit/Paper plugin: not supported, NOT loaded";
                else kind = "unknown jar";
            } catch (IOException e) {
                kind = "not a readable jar, NOT loaded: " + e.getMessage(); // the others still load
            }
            log(p.getFileName() + ": " + kind);
        }
        log(fabric + " Fabric-format jar(s) in " + dir + " go to the Fabric layer");
    }

    private static void log(String s) { Main.log("mods: " + s); }
}
