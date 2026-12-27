package dev.universalcraft.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Minecraft 1.12.2 as Legacy Fabric runs it: the game jar, Legacy Fabric's intermediary names (which are numbered
 * independently of Fabric's: class_2248 is Block in 1.21 but something else in 1.12.2), and the CC0 yarn names both
 * projects publish, which are the only legal bridge between the two (Mojang published no mappings for 1.12.2).
 * Everything is downloaded into the shared game cache on first use.
 */
public final class Legacy112 {
    public static final String VERSION = "1.12.2";
    static final String LF_YARN = "1.12.2+build.604";
    static final String YARN_121 = "1.21.10+build.3";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();

    /** 1.12.2 classes under Legacy Fabric intermediary names, as they are at runtime. */
    public final Map<String, ClassInfo> classes = new HashMap<>();
    /** The same classes under Legacy Fabric yarn names. */
    public final Map<String, ClassInfo> named = new HashMap<>();
    final Map<String, byte[]> obfBytes = new HashMap<>();
    final Map<String, ClassInfo> obf = new HashMap<>();
    final Remapper obfToInt, intToNamed, namedToInt;
    final Names namedToIntNames;
    final Names yarn121;

    public Legacy112(Path cache) throws IOException {
        Files.createDirectories(cache);
        Path server = file(cache, VERSION + "-server.jar", () -> {
            JsonObject meta = JsonParser.parseString(Files.readString(versionJson(cache))).getAsJsonObject();
            return get(meta.getAsJsonObject("downloads").getAsJsonObject("server").get("url").getAsString());
        });
        for (var e : Game.unzip(Files.readAllBytes(server)).entrySet()) {
            // The server jar bundles its libraries; only the game's own classes are obfuscated or under net/minecraft.
            String n = e.getKey();
            if (!n.endsWith(".class") || (n.contains("/") && !n.startsWith("net/minecraft/"))) continue;
            ClassInfo c = ClassInfo.read(e.getValue());
            obf.put(c.name, c);
            obfBytes.put(c.name, e.getValue());
        }
        Names toInt = Names.tiny(tiny(cache, "legacyfabric-" + VERSION + "-intermediary.tiny",
                "https://maven.legacyfabric.net/net/legacyfabric/intermediary/" + VERSION + "/intermediary-" + VERSION + "-v2.jar"));
        obfToInt = toInt.remapper(obf::get);
        obf.values().forEach(c -> { ClassInfo m = Game.remap(c, obfToInt); classes.put(m.name, m); });
        Names toNamed = Names.tiny(tiny(cache, "legacyfabric-" + LF_YARN + "-yarn.tiny",
                "https://maven.legacyfabric.net/net/legacyfabric/yarn/" + LF_YARN + "/yarn-" + LF_YARN + "-v2.jar"));
        intToNamed = toNamed.remapper(classes::get);
        classes.values().forEach(c -> { ClassInfo m = Game.remap(c, intToNamed); named.put(m.name, m); });
        namedToIntNames = invert(toNamed, classes);
        namedToInt = namedToIntNames.remapper(named::get);
        yarn121 = Names.tiny(tiny(cache, YARN_121 + "-yarn.tiny",
                "https://maven.fabricmc.net/net/fabricmc/yarn/" + YARN_121 + "/yarn-" + YARN_121 + "-v2.jar"));
    }

    /**
     * {@code named CACHE OUT.jar}: the 1.12.2 server's game classes under yarn names, to compile against.
     * {@code back CACHE IN.jar OUT.jar}: a jar compiled against those names, turned to runtime (intermediary) names.
     */
    public static void main(String[] args) throws IOException {
        Legacy112 g = new Legacy112(Path.of(args[1]));
        Map<String, byte[]> out;
        Path to;
        if (args[0].equals("named")) {
            out = g.namedJar();
            to = Path.of(args[2]);
        } else {
            out = new java.util.LinkedHashMap<>();
            Map<String, byte[]> in = Game.unzip(Files.readAllBytes(Path.of(args[2])));
            Map<String, ClassInfo> own = new HashMap<>();
            in.forEach((n, b) -> { if (n.endsWith(".class")) { ClassInfo c = ClassInfo.read(b); own.put(c.name, c); } });
            Remapper back = g.namedToIntNames.remapper(n -> own.containsKey(n) ? own.get(n) : g.named.get(n));
            for (var e : in.entrySet()) {
                if (!e.getKey().endsWith(".class")) { out.put(e.getKey(), e.getValue()); continue; }
                var w = new org.objectweb.asm.ClassWriter(0);
                new org.objectweb.asm.ClassReader(e.getValue()).accept(new org.objectweb.asm.commons.ClassRemapper(w, back), 0);
                out.put(e.getKey(), w.toByteArray());
            }
            to = Path.of(args[3]);
        }
        Port112.zip(to, out);
    }

    /** Server classes under yarn names, for compiling UniversalCraft's own 1.12.2 code. */
    Map<String, byte[]> namedJar() {
        Map<String, byte[]> out = new HashMap<>();
        obfBytes.forEach((n, b) -> {
            var w = new org.objectweb.asm.ClassWriter(0);
            new org.objectweb.asm.ClassReader(b).accept(new org.objectweb.asm.commons.ClassRemapper(
                    new org.objectweb.asm.commons.ClassRemapper(w, intToNamed), obfToInt), 0);
            out.put(intToNamed.mapType(obfToInt.mapType(n)) + ".class", w.toByteArray());
        });
        return out;
    }

    /** Inverts an intermediary-to-named mapping; member keys are re-spelled with named descriptors. */
    private static Names invert(Names n, Map<String, ClassInfo> intClasses) {
        Remapper r = n.remapper(intClasses::get);
        Names out = new Names();
        n.classes.forEach((a, b) -> out.classes.put(b, a));
        n.methods.forEach((owner, m) -> m.forEach((key, to) -> {
            int i = key.indexOf('(');
            out.method(r.mapType(owner), to + r.mapMethodDesc(key.substring(i)), key.substring(0, i));
        }));
        n.fields.forEach((owner, m) -> m.forEach((key, to) -> {
            int i = key.indexOf(':');
            out.field(r.mapType(owner), to + ":" + r.mapDesc(key.substring(i + 1)), key.substring(0, i));
        }));
        return out;
    }

    private interface Fetch { byte[] get() throws IOException; }

    private static Path file(Path cache, String name, Fetch fetch) throws IOException {
        Path f = cache.resolve(name);
        if (!Files.exists(f)) Game.save(f, fetch.get(), null);
        return f;
    }

    private static Path versionJson(Path cache) throws IOException {
        return file(cache, VERSION + ".json", () -> {
            JsonObject manifest = JsonParser.parseString(new String(
                    get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : manifest.getAsJsonArray("versions")) {
                if (e.getAsJsonObject().get("id").getAsString().equals(VERSION)) return get(e.getAsJsonObject().get("url").getAsString());
            }
            throw new IOException("Mojang does not list " + VERSION);
        });
    }

    private static List<String> tiny(Path cache, String name, String url) throws IOException {
        Path f = file(cache, name, () -> {
            byte[] t = Game.unzip(get(url)).get("mappings/mappings.tiny");
            if (t == null) throw new IOException("No mappings in " + url);
            return t;
        });
        List<String> l = new ArrayList<>(Files.readAllLines(f));
        l.removeIf(String::isEmpty);
        return l;
    }

    static byte[] get(String url) throws IOException {
        try {
            HttpResponse<byte[]> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(5))
                    .header("User-Agent", "UniversalCraft").build(), HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() != 200) throw new IOException("HTTP " + r.statusCode() + " for " + url);
            return r.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }
}
