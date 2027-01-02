package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * One Minecraft version, indexed under the names Fabric uses at runtime: version-stable intermediary names up to
 * 1.21.11, and Mojang's own names from 26.1 on, which ships unobfuscated. Members called "intermediary" below hold
 * runtime names; for a {@link #named} version they equal Mojang's.
 */
public final class Game {
    private static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();

    public final String version;
    /** Whether this version runs under Mojang's names. */
    public final boolean named;
    /** Classes by runtime name. */
    public final Map<String, ClassInfo> classes = new HashMap<>();

    private final Path cache;
    private final java.util.Set<String> resources = new java.util.HashSet<>();
    private final JsonObject meta;
    private final Map<String, byte[]> obfBytes = new HashMap<>();
    private final Map<String, ClassInfo> obf = new HashMap<>();
    private final Map<String, String> toObf = new HashMap<>();
    private final Remapper toIntermediary;
    private final Map<String, ClassNode> nodes = new HashMap<>();
    private Mojang mojang;
    private Mojang srg;

    /**
     * The client jar is always used, even on a dedicated server: it contains the common code too, and
     * mods carry client classes that must be checked wherever the conversion happens to run.
     */
    public Game(String version, Path cache) throws IOException {
        this.version = version;
        this.cache = Files.createDirectories(cache);
        this.meta = versionMeta();
        this.named = !meta.getAsJsonObject("downloads").has("client_mappings");
        for (var e : unzip(Files.readAllBytes(download("client", "jar"))).entrySet()) {
            if (!e.getKey().endsWith(".class")) {
                resources.add(e.getKey());
                continue;
            }
            ClassInfo info = ClassInfo.read(e.getValue());
            obf.put(info.name, info);
            obfBytes.put(info.name, e.getValue());
        }
        Names names = named ? new Names() : Names.tiny(intermediary());
        toIntermediary = names.remapper(obf::get);
        obf.values().forEach(c -> {
            ClassInfo mapped = remap(c, toIntermediary);
            classes.put(mapped.name, mapped);
            toObf.put(mapped.name, c.name);
        });
    }

    /** Whether the client jar has a file, such as a texture. */
    boolean hasResource(String path) {
        return resources.contains(path);
    }

    /** Full bytecode of a game class under runtime names, for checking mixin injection points. */
    public ClassNode node(String name) {
        return nodes.computeIfAbsent(name, k -> {
            ClassNode node = new ClassNode();
            new ClassReader(obfBytes.get(toObf.get(k)))
                    .accept(new ClassRemapper(node, toIntermediary), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        });
    }

    /** Mojang's names for this version, both as an index and as a mapping to intermediary. */
    public Mojang mojang() throws IOException {
        if (mojang != null) return mojang;
        return mojang = index(toNamed());
    }

    /**
     * The names Forge 1.17 to 1.20.4 mods are compiled to: Mojang's class names with MCPConfig's SRG member names
     * (m_123_, f_123_). SRG ids start from the obfuscated names, as intermediary does, so both meet there.
     */
    public Mojang srg() throws IOException {
        if (srg != null) return srg;
        Names toSrg = Names.tsrg(mcpConfig(), obf::get);
        toSrg.classes.putAll(Names.proguard(Files.readAllLines(download("client_mappings", "txt"))).classes);
        return srg = index(toSrg.remapper(obf::get));
    }

    private Mojang index(Remapper toNamed) {
        Map<String, ClassInfo> named = new HashMap<>();
        Names out = new Names();
        for (ClassInfo c : obf.values()) {
            ClassInfo m = remap(c, toNamed);
            named.put(m.name, m);
            out.classes.put(m.name, toIntermediary.mapType(c.name));
            for (String key : c.methods.keySet()) {
                int i = key.indexOf('(');
                String name = key.substring(0, i), desc = key.substring(i);
                out.method(m.name, toNamed.mapMethodName(c.name, name, desc) + toNamed.mapMethodDesc(desc),
                        toIntermediary.mapMethodName(c.name, name, desc));
            }
            for (String key : c.fields.keySet()) {
                int i = key.indexOf(':');
                String name = key.substring(0, i), desc = key.substring(i + 1);
                out.field(m.name, toNamed.mapFieldName(c.name, name, desc) + ":" + toNamed.mapDesc(desc),
                        toIntermediary.mapFieldName(c.name, name, desc));
            }
        }
        return new Mojang(named, out);
    }

    boolean mojangHas(String c) {
        try {
            return mojang().classes().containsKey(c);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private Remapper toNamed() throws IOException {
        return (named ? new Names() : Names.proguard(Files.readAllLines(download("client_mappings", "txt")))).remapper(obf::get);
    }

    /** Every class with its code, under Mojang's names, one at a time. */
    void namedNodes(java.util.function.Consumer<ClassNode> sink) throws IOException {
        Remapper toNamed = toNamed();
        for (byte[] b : obfBytes.values()) {
            ClassNode node = new ClassNode();
            new ClassReader(b).accept(new ClassRemapper(node, toNamed), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            sink.accept(node);
        }
    }

    public record Mojang(Map<String, ClassInfo> classes, Names toIntermediary) { }

    static ClassInfo remap(ClassInfo c, Remapper r) {
        ClassInfo out = new ClassInfo(r.mapType(c.name), c.access, c.superName == null ? null : r.mapType(c.superName),
                c.interfaces.stream().map(r::mapType).toList());
        c.permitted.forEach(p -> out.permitted.add(r.mapType(p)));
        c.methods.forEach((key, acc) -> {
            int i = key.indexOf('(');
            String desc = key.substring(i);
            out.methods.put(r.mapMethodName(c.name, key.substring(0, i), desc) + r.mapMethodDesc(desc), acc);
        });
        c.fields.forEach((key, acc) -> {
            int i = key.indexOf(':');
            String desc = key.substring(i + 1);
            out.fields.put(r.mapFieldName(c.name, key.substring(0, i), desc) + ":" + r.mapDesc(desc), acc);
        });
        return out;
    }

    // ---- downloads ----

    private JsonObject versionMeta() throws IOException {
        Path file = cache.resolve(version + ".json");
        if (!Files.exists(file)) {
            JsonObject manifest = JsonParser.parseString(new String(get(MANIFEST), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject found = null;
            for (JsonElement e : manifest.getAsJsonArray("versions")) {
                if (e.getAsJsonObject().get("id").getAsString().equals(version)) found = e.getAsJsonObject();
            }
            if (found == null) throw new IOException("Mojang does not list a Minecraft version named " + version);
            save(file, get(found.get("url").getAsString()), found.get("sha1").getAsString());
        }
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    Path cached(String file) {
        return cache.resolve(file);
    }

    private Path download(String kind, String ext) throws IOException {
        JsonObject d = meta.getAsJsonObject("downloads").getAsJsonObject(kind);
        if (d == null) throw new IOException("Minecraft " + version + " has no " + kind + " download");
        Path file = cache.resolve(version + "-" + kind + "." + ext);
        if (!Files.exists(file)) save(file, get(d.get("url").getAsString()), d.get("sha1").getAsString());
        return file;
    }

    private List<String> intermediary() throws IOException {
        Path file = cache.resolve(version + "-intermediary.tiny");
        if (!Files.exists(file)) {
            byte[] jar = get("https://maven.fabricmc.net/net/fabricmc/intermediary/" + version
                    + "/intermediary-" + version + "-v2.jar");
            byte[] tiny = unzip(jar).get("mappings/mappings.tiny");
            if (tiny == null) throw new IOException("No intermediary mappings inside the download for " + version);
            save(file, tiny, null);
        }
        return Files.readAllLines(file);
    }

    private List<String> mcpConfig() throws IOException {
        Path file = cache.resolve(version + "-srg.tsrg");
        if (!Files.exists(file)) {
            String base = "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/";
            // Releases are named after the game version, sometimes followed by a build time.
            String listing = new String(get(base + "maven-metadata.xml"), StandardCharsets.UTF_8), build = null;
            var m = java.util.regex.Pattern.compile("<version>(" + java.util.regex.Pattern.quote(version) + "(?:-[\\d.]+)?)</version>").matcher(listing);
            while (m.find()) if (build == null || m.group(1).compareTo(build) > 0) build = m.group(1);
            if (build == null) throw new IOException("Forge publishes no SRG names for Minecraft " + version);
            String url = base + build + "/mcp_config-" + build + ".zip";
            byte[] zip = get(url);
            String sha1 = new String(get(url + ".sha1"), StandardCharsets.UTF_8).strip();
            if (!hash("SHA-1", zip).equalsIgnoreCase(sha1)) throw new IOException("Checksum mismatch for " + url);
            byte[] tsrg = unzip(zip).get("config/joined.tsrg");
            if (tsrg == null) throw new IOException("No joined.tsrg inside " + url);
            save(file, tsrg, null);
        }
        return Files.readAllLines(file);
    }

    /** Downloads a file; a dropped connection or a server error is tried again, a missing file is not. */
    static byte[] get(String url) throws IOException {
        return retry(url, 1000, () -> HTTP.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(5)).header("User-Agent", "UniversalCraft").build(),
                HttpResponse.BodyHandlers.ofByteArray()));
    }

    interface Request {
        HttpResponse<byte[]> send() throws IOException, InterruptedException;
    }

    /** Sends up to {@value #TRIES} times and waits twice as long after each failure. */
    static byte[] retry(String url, long wait, Request request) throws IOException {
        for (int n = 1; ; n++) {
            IOException failure;
            try {
                HttpResponse<byte[]> r = request.send();
                if (r.statusCode() == 200) return r.body();
                failure = new IOException("HTTP " + r.statusCode() + " for " + url);
                if (r.statusCode() < 500 && r.statusCode() != 429) throw failure;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while downloading " + url, e);
            } catch (IOException e) {
                if (e.getMessage() != null && e.getMessage().startsWith("HTTP ")) throw e;
                failure = new IOException(e.getMessage() + " (" + url + ")", e);
            }
            if (n == TRIES) throw failure;
            try {
                Thread.sleep(wait << (n - 1));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw failure;
            }
        }
    }

    static final int TRIES = 5;

    /** Writes via a temporary file so an interrupted run never leaves a truncated cache entry. */
    static void save(Path file, byte[] data, String sha1) throws IOException {
        if (sha1 != null && !hash("SHA-1", data).equalsIgnoreCase(sha1)) {
            throw new IOException("Checksum mismatch for " + file.getFileName());
        }
        Path tmp = Files.createTempFile(file.getParent(), "download", ".part"); // unique: several runs may share a cache
        Files.write(tmp, data);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    static String hash(String algorithm, byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(data));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * The files of a jar, read through its central directory as Java's own {@link ZipFile} does. A stream reader
     * ({@code ZipInputStream}) fails on jars that are fine to the game, such as stored entries with a data descriptor,
     * which .NET's zip writes, and silently reads nothing from a jar with bytes before the first entry.
     * Backslashes in names become slashes. An entry whose name points outside the folder it would be unpacked into is
     * refused. An empty input has no files.
     */
    static Map<String, byte[]> unzip(byte[] zip) throws IOException {
        Map<String, byte[]> files = entries(zip);
        // A mod that packs its own copy of the Mixin library would take over from the game's and break every mixin.
        files.keySet().removeIf(Game::bundledMixin);
        return files;
    }

    static boolean bundledMixin(String name) {
        return name.startsWith("org/spongepowered/asm/") || name.startsWith("org/spongepowered/tools/")
                || name.startsWith("META-INF/services/org.spongepowered.");
    }

    private static Map<String, byte[]> entries(byte[] zip) throws IOException {
        Map<String, byte[]> out = new java.util.LinkedHashMap<>();
        if (zip.length == 0) return out;
        Path file = Files.createTempFile("uc-unzip", ".jar");
        try {
            Files.write(file, zip);
            try (ZipFile in = new ZipFile(file.toFile())) {
                for (var all = in.entries(); all.hasMoreElements(); ) {
                    ZipEntry e = all.nextElement();
                    String name = e.getName().replace('\\', '/');
                    if (e.isDirectory() || name.endsWith("/")) continue;
                    if (outside(name)) {
                        System.err.println("UniversalCraft: refused an entry that points outside its jar: " + e.getName());
                        continue;
                    }
                    try (var data = in.getInputStream(e)) {
                        out.put(name, data.readAllBytes());
                    }
                }
            }
        } finally {
            Files.deleteIfExists(file);
        }
        return out;
    }

    private static boolean outside(String name) {
        if (name.startsWith("/") || name.matches("(?s)[A-Za-z]:.*")) return true;
        for (String part : name.split("/")) if (part.equals("..")) return true;
        return false;
    }
}
