package dev.universalcraft.installer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;

/**
 * Puts UniversalCraft into the official Minecraft launcher: the loader jar into {@code libraries/}, a version that
 * inherits from the game's own into {@code versions/}, and one profile into the launcher's profile file(s). It reads
 * and writes nothing else; the launcher's account files are never touched. Everything is checked before the first
 * write, so a profile file that cannot be read leaves the folder as it was.
 */
public final class Installer {
    /** The launcher's own version and the Microsoft Store version keep their profiles in different files. */
    static final List<String> PROFILE_FILES = List.of("launcher_profiles.json", "launcher_profiles_microsoft_store.json");
    static final String MAIN_CLASS = "dev.universalcraft.loader.Main";
    static final String DEFAULT_GAME_FOLDER = "universalcraft-game";
    /**
     * Works around a fault of Java on Windows that can close the game without a crash report while it loads, with or
     * without UniversalCraft: the shader compiler uses much stack and calls back into Java, whose stack check then
     * leaves the thread's recorded stack limit behind, and Windows ends the process at the next exception below it.
     * 38 is the highest value Java 25 accepts on Windows. src/prism has the same option.
     */
    static final String STACK_OPTION = "-XX:StackShadowPages=38";

    /** What this installer installs: the versions, and the libraries the launcher downloads ({@code name url}). */
    record Info(String loader, String minecraft, String released, List<String[]> libraries) {
        String versionId() { return "universalcraft-" + loader + "-" + minecraft; }
        String profileKey() { return "universalcraft-" + minecraft; }
        String artifact() { return "universalcraft-loader-mc" + minecraft; }
        String libraryName() { return "dev.universalcraft:" + artifact() + ":" + loader; }
        String libraryPath() { return "dev/universalcraft/" + artifact() + "/" + loader + "/" + artifact() + "-" + loader + ".jar"; }

        static Info bundled() throws IOException {
            Properties p = new Properties();
            try (InputStream in = resource("info.properties")) {
                p.load(in);
            }
            List<String[]> libs = new ArrayList<>();
            try (InputStream in = resource("libraries.txt")) {
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    if (!line.isBlank()) libs.add(line.trim().split(" "));
                }
            }
            return new Info(p.getProperty("loader"), p.getProperty("minecraft"), p.getProperty("released"), libs);
        }
    }

    static InputStream resource(String name) throws IOException {
        InputStream in = Installer.class.getResourceAsStream("/universalcraft-installer/" + name);
        if (in == null) throw new IOException("this installer is incomplete (no " + name + "); download it again");
        return in;
    }

    /** What was done; {@code backups} are the copies of profile files as they were. */
    public record Result(String versionId, Path gameDir, List<Path> profilesChanged, List<Path> backups) { }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().serializeNulls().create();

    private Installer() { }

    /**
     * @param mcDir   the launcher's folder ({@code .minecraft})
     * @param gameDir where this profile keeps mods, worlds and settings; null: {@code <mcDir>/universalcraft-game} for a
     *                new profile, and whatever an existing profile already says
     * @param loader  the loader jar's content
     */
    static Result install(Path mcDir, Path gameDir, Info info, byte[] loader) throws IOException {
        mcDir = mcDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(mcDir)) throw new IOException("there is no folder " + mcDir);
        List<Path> files = new ArrayList<>();
        for (String name : PROFILE_FILES) {
            if (Files.exists(mcDir.resolve(name))) files.add(mcDir.resolve(name));
        }
        if (files.isEmpty()) {
            throw new IOException("there is no " + PROFILE_FILES.get(0) + " in " + mcDir + ". Is this the launcher's folder? Start the Minecraft launcher once, close it, and try again.");
        }
        // Read and change every profile file in memory first: nothing is written unless all of them can be read.
        List<String> changed = new ArrayList<>();
        Path used = null;
        for (Path file : files) {
            JsonObject root = read(file);
            JsonElement profiles = root.get("profiles");
            if (profiles == null) root.add("profiles", profiles = new JsonObject());
            if (!profiles.isJsonObject()) throw new IOException("cannot understand " + file + " (\"profiles\" is not an object); nothing was changed");
            JsonObject all = profiles.getAsJsonObject();
            JsonElement old = all.get(info.profileKey());
            if (old != null && !old.isJsonObject()) throw new IOException("cannot understand " + file + " (the profile " + info.profileKey() + "); nothing was changed");
            JsonObject profile = old == null ? new JsonObject() : old.getAsJsonObject().deepCopy();
            if (old == null) {
                String now = Instant.now().toString();
                profile.addProperty("name", "UniversalCraft " + info.minecraft());
                profile.addProperty("type", "custom");
                profile.addProperty("created", now);
                profile.addProperty("lastUsed", now);
                profile.addProperty("icon", "Furnace");
                profile.addProperty("gameDir", (gameDir != null ? gameDir.toAbsolutePath().normalize() : mcDir.resolve(DEFAULT_GAME_FOLDER)).toString());
            } else if (gameDir != null) {
                profile.addProperty("gameDir", gameDir.toAbsolutePath().normalize().toString());
            }
            profile.addProperty("lastVersionId", info.versionId());
            if (used == null) used = profile.has("gameDir") && profile.get("gameDir").isJsonPrimitive() ? Path.of(profile.get("gameDir").getAsString()) : mcDir;
            if (profile.equals(old)) {
                changed.add(null);
            } else {
                all.add(info.profileKey(), profile);
                changed.add(GSON.toJson(root) + "\n");
            }
        }

        writeFiles(mcDir, info, loader);

        List<Path> written = new ArrayList<>(), backups = new ArrayList<>();
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        for (int i = 0; i < files.size(); i++) {
            if (changed.get(i) == null) continue;
            Path file = files.get(i), backup = file.resolveSibling(file.getFileName() + ".uc-backup-" + stamp);
            for (int n = 2; Files.exists(backup); n++) backup = file.resolveSibling(file.getFileName() + ".uc-backup-" + stamp + "-" + n);
            Files.copy(file, backup);
            backups.add(backup);
            write(file, changed.get(i).getBytes(StandardCharsets.UTF_8));
            written.add(file);
        }
        Files.createDirectories(used.resolve("mods"));
        return new Result(info.versionId(), used, written, backups);
    }

    /** The loader jar and the version file, without any profile: what a manual installation copies by hand. */
    static void writeFiles(Path mcDir, Info info, byte[] loader) throws IOException {
        write(mcDir.resolve("libraries").resolve(info.libraryPath()), loader);
        Path version = mcDir.resolve("versions").resolve(info.versionId());
        write(version.resolve(info.versionId() + ".json"), (GSON.toJson(versionFile(info, loader)) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    /** The version the launcher starts: the game's own, plus the loader's main class and libraries. */
    static JsonObject versionFile(Info info, byte[] loader) {
        JsonObject out = new JsonObject();
        out.addProperty("id", info.versionId());
        out.addProperty("inheritsFrom", info.minecraft());
        out.addProperty("type", "release");
        out.addProperty("time", info.released());
        out.addProperty("releaseTime", info.released());
        out.addProperty("mainClass", MAIN_CLASS);
        JsonObject arguments = new JsonObject();
        arguments.add("game", new JsonArray());
        JsonArray jvm = new JsonArray();
        jvm.add(onWindows(STACK_OPTION));
        arguments.add("jvm", jvm);
        out.add("arguments", arguments);
        JsonArray libraries = new JsonArray();
        // The loader is not on any server: the empty url and the hash tell the launcher to use the file that is there.
        JsonObject artifact = new JsonObject();
        artifact.addProperty("path", info.libraryPath());
        artifact.addProperty("url", "");
        artifact.addProperty("sha1", sha1(loader));
        artifact.addProperty("size", loader.length);
        JsonObject downloads = new JsonObject();
        downloads.add("artifact", artifact);
        JsonObject own = new JsonObject();
        own.addProperty("name", info.libraryName());
        own.add("downloads", downloads);
        libraries.add(own);
        for (String[] l : info.libraries()) {
            JsonObject library = new JsonObject();
            library.addProperty("name", l[0]);
            library.addProperty("url", l[1]);
            libraries.add(library);
        }
        out.add("libraries", libraries);
        return out;
    }

    /** An argument in the launcher's format that only applies on Windows. */
    private static JsonObject onWindows(String argument) {
        JsonObject os = new JsonObject();
        os.addProperty("name", "windows");
        JsonObject rule = new JsonObject();
        rule.addProperty("action", "allow");
        rule.add("os", os);
        JsonArray rules = new JsonArray();
        rules.add(rule);
        JsonObject out = new JsonObject();
        out.add("rules", rules);
        out.addProperty("value", argument);
        return out;
    }

    /** A profile file as an object, or an error. Strict: a half-written file must not be "repaired" by rewriting it. */
    private static JsonObject read(Path file) throws IOException {
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) text = text.substring(1);
            JsonReader reader = new JsonReader(new StringReader(text));
            reader.setStrictness(Strictness.STRICT);
            JsonElement root = GSON.getAdapter(JsonElement.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT || root == null || !root.isJsonObject()) throw new IOException("not one JSON object");
            return root.getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new IOException("cannot read " + file + " (" + e.getMessage() + "); nothing was changed", e);
        }
    }

    /** Writes through a temporary file, and not at all when the file already holds exactly this. */
    private static void write(Path file, byte[] content) throws IOException {
        if (Files.isRegularFile(file) && java.util.Arrays.equals(Files.readAllBytes(file), content)) return;
        Files.createDirectories(file.getParent());
        Path part = Files.createTempFile(file.getParent(), "uc-", ".part");
        try {
            Files.write(part, content);
            try {
                Files.move(part, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(part);
        }
    }

    private static String sha1(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
