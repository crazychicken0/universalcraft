package dev.universalcraft.loader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** The ids a jar in mods/ declares and what it was built for, read without any parser library. */
record ModJar(String file, Set<String> ids, String loader, String minecraft) {
    static ModJar read(Path jar) {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            String neo = text(z, "META-INF/neoforge.mods.toml"), forge = text(z, "META-INF/mods.toml"), fabric = text(z, "fabric.mod.json");
            String toml = neo != null ? neo : forge;
            String own = text(z, "universalcraft.mod.json");
            Set<String> ids = new LinkedHashSet<>();
            String loader = neo != null ? "NeoForge" : forge != null ? "Forge" : fabric != null ? "Fabric" : "";
            if (fabric != null) {
                Matcher m = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(fabric);
                if (m.find()) ids.add(m.group(1));
                if (neo == null && forge == null) loader = "Fabric";
            }
            if (own != null && toml == null && fabric == null && z.getEntry("mcmod.info") == null) {
                Matcher m = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(own);
                if (m.find()) ids.add(m.group(1));
                loader = "UniversalCraft";
            }
            String minecraft = "";
            if (toml != null) {
                // Only the ids under [[mods]]; [[dependencies.x]] has modId too.
                Matcher table = Pattern.compile("(?ms)^\\s*\\[\\[\\s*mods\\s*\\]\\](.*?)(?=^\\s*\\[|\\z)").matcher(toml);
                while (table.find()) {
                    Matcher m = Pattern.compile("(?m)^\\s*modId\\s*=\\s*[\"']([^\"']+)[\"']").matcher(table.group(1));
                    if (m.find()) ids.add(m.group(1));
                }
                Matcher mc = Pattern.compile("(?s)modId\\s*=\\s*[\"']minecraft[\"'][^\\[]*?versionRange\\s*=\\s*[\"']\\s*[\\[(]?\\s*(1\\.\\d+(?:\\.\\d+)?|2\\d\\.\\d+)").matcher(toml);
                if (mc.find()) minecraft = mc.group(1);
            }
            Matcher named = Pattern.compile("(?<![\\d.])1\\.(?:\\d\\d?)(?:\\.\\d+)?(?![\\d])").matcher(jar.getFileName().toString());
            if (named.find()) minecraft = named.group();
            return new ModJar(jar.getFileName().toString(), ids, loader, minecraft);
        } catch (IOException e) {
            return new ModJar(jar.getFileName().toString(), Set.of(), "", "");
        }
    }

    /** The entry of that name; some zip writers, .NET's among them, have written the slashes as backslashes. */
    static ZipEntry entry(ZipFile z, String name) {
        ZipEntry e = z.getEntry(name);
        return e != null ? e : z.getEntry(name.replace('/', '\\'));
    }

    private static String text(ZipFile z, String name) throws IOException {
        ZipEntry e = entry(z, name);
        if (e == null) return null;
        try (var in = z.getInputStream(e)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    String builtFor() {
        return (loader.isEmpty() ? "an unknown loader" : loader) + (minecraft.isEmpty() ? "" : " for Minecraft " + minecraft);
    }
}
