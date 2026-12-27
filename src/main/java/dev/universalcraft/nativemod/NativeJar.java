package dev.universalcraft.nativemod;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * A jar written for UniversalCraft, and the copy of it that the Fabric layer loads: the same files plus a generated
 * {@code fabric.mod.json} and, for textures that come without them, the game's model files. Nothing is converted. Used
 * by the loader and by the plain Fabric mod alike.
 */
public final class NativeJar {
    /** Part of every copy's fingerprint; raise it when the copy changes. */
    private static final String REVISION = "uc-native-1";
    /** The custom field of the generated file that marks the mod and holds what starting it needs. */
    public static final String CUSTOM = "universalcraft:native";

    private static final Pattern TEXTURE = Pattern.compile("assets/([a-z0-9_.-]+)/textures/(block|item)/([a-z0-9_./-]+)\\.png");

    private NativeJar() {
    }

    public record Mod(Path file, ModInfo info) { }

    /**
     * @param mods    the jars to load, in the order given
     * @param handled the jars that are for UniversalCraft alone, good or bad: nothing else should try them
     */
    public record Scan(List<Mod> mods, List<Path> handled) { }

    /** The kind of jar the other info file makes it, or null. Such a file wins over {@code universalcraft.mod.json}. */
    private static String other(ZipFile zip) {
        if (zip.getEntry("fabric.mod.json") != null) return "fabric.mod.json";
        for (String name : List.of("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "mcmod.info")) {
            if (zip.getEntry(name) != null || zip.getEntry(name.replace('/', '\\')) != null) return name;
        }
        return null;
    }

    /**
     * Finds the mods among these jars. Every jar that cannot be used gets one line that names it; the rest go on.
     *
     * @param taken mod ids that something else already has
     */
    public static Scan scan(List<Path> jars, java.util.function.Predicate<String> taken, Consumer<String> error, Consumer<String> info) {
        List<Mod> mods = new ArrayList<>();
        List<Path> handled = new ArrayList<>();
        Map<String, Path> ids = new LinkedHashMap<>();
        for (Path jar : jars) {
            String file = jar.getFileName().toString();
            String text;
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                ZipEntry entry = zip.getEntry(ModInfo.FILE);
                if (entry == null) continue;
                String other = other(zip);
                if (other != null) {
                    info.accept(file + ": holds " + ModInfo.FILE + " and " + other + "; " + other + " is used");
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            } catch (IOException e) {
                continue; // not a readable jar: whoever scans all jars says so
            }
            handled.add(jar);
            try {
                ModInfo mod = ModInfo.parse(text);
                for (String w : mod.warnings()) info.accept(file + ": " + ModInfo.FILE + ": " + w);
                Path first = ids.putIfAbsent(mod.id(), jar);
                if (first != null) error.accept(file + ": \"id\" is \"" + mod.id() + "\", the same as in " + first.getFileName() + "; this mod is not loaded");
                else if (taken.test(mod.id())) error.accept(file + ": \"id\" is \"" + mod.id() + "\", which another installed mod has; this mod is not loaded");
                else mods.add(new Mod(jar, mod));
            } catch (ModInfo.Bad e) {
                error.accept(file + ": " + e.getMessage() + ". This mod is not loaded.");
            }
        }
        return new Scan(List.copyOf(mods), List.copyOf(handled));
    }

    /** Changes when the jar or the way copies are made changes. */
    public static String fingerprint(byte[] jar) {
        try {
            return REVISION + ":" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jar));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The generated {@code fabric.mod.json}. */
    static String fabricModJson(ModInfo mod, String file, String fingerprint) {
        JsonObject o = new JsonObject();
        o.addProperty("schemaVersion", 1);
        o.addProperty("id", mod.id());
        o.addProperty("version", mod.version());
        o.addProperty("name", mod.name());
        o.addProperty("description", mod.description());
        JsonArray authors = new JsonArray();
        mod.authors().forEach(authors::add);
        o.add("authors", authors);
        if (!mod.license().isEmpty()) o.addProperty("license", mod.license());
        o.addProperty("environment", "*");
        JsonObject depends = new JsonObject();
        depends.addProperty("universalcraft", "*");
        o.add("depends", depends);
        // The mod's own dependencies are checked when it starts, so that one missing mod leaves out this mod only.
        JsonObject start = new JsonObject();
        start.addProperty("main", mod.main());
        start.addProperty("file", file);
        JsonObject needs = new JsonObject();
        mod.depends().forEach(needs::addProperty);
        start.add("depends", needs);
        JsonObject custom = new JsonObject();
        custom.add(CUSTOM, start);
        custom.addProperty("universalcraft:source", fingerprint);
        o.add("custom", custom);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(o);
    }

    /** The copy to give the Fabric layer. */
    public static byte[] copy(Mod mod) throws IOException {
        String fingerprint = fingerprint(Files.readAllBytes(mod.file()));
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(mod.file().toFile())) {
            for (ZipEntry e : Collections.list(zip.entries())) {
                if (e.isDirectory()) continue;
                try (InputStream in = zip.getInputStream(e)) {
                    files.put(e.getName(), in.readAllBytes());
                }
            }
        }
        generate(files).forEach(files::putIfAbsent);
        files.put("fabric.mod.json", fabricModJson(mod.info(), mod.file().getFileName().toString(), fingerprint).getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var e : files.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTime(0);
                zip.putNextEntry(entry);
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    /**
     * The model files for textures, so that a mod need not hold any file in the game's formats. A block texture
     * {@code textures/block/x.png} makes block x a cube with it on every side; an item texture
     * {@code textures/item/x.png} makes item x a flat item. A file the mod has itself wins.
     */
    static Map<String, byte[]> generate(Map<String, byte[]> files) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (String name : files.keySet()) {
            Matcher m = TEXTURE.matcher(name);
            if (!m.matches()) continue;
            String ns = m.group(1), kind = m.group(2), path = m.group(3), assets = "assets/" + ns + "/";
            String model = ns + ":" + kind + "/" + path;
            if (kind.equals("block")) {
                put(out, assets + "blockstates/" + path + ".json", "{\"variants\":{\"\":{\"model\":\"" + model + "\"}}}");
                put(out, assets + "models/block/" + path + ".json", "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + model + "\"}}");
            } else {
                put(out, assets + "models/item/" + path + ".json", "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + model + "\"}}");
            }
            // A block's own item texture, if it has one, is what its item shows.
            if (kind.equals("item") || !files.containsKey(assets + "textures/item/" + path + ".png")) {
                put(out, assets + "items/" + path + ".json", "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + model + "\"}}");
            }
        }
        return out;
    }

    private static void put(Map<String, byte[]> out, String name, String json) {
        out.put(name, json.getBytes(StandardCharsets.UTF_8));
    }
}
