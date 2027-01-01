package dev.universalcraft.loader;

import net.fabricmc.api.EnvType;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * Runtime translation (M3): raw Forge / NeoForge / Legacy Forge jars in mods/ are converted at startup by the
 * UniversalCraft CLI (today's engine, unchanged) in a child JVM, and the result is cached on disk under
 * {@code <sha256 of the mod>-<UC version>-mc<game version>.jar}, with the converter's verdict beside it. The UC version
 * is the loader version plus a hash of the CLI jar, so any change to the engine gives new keys. Mods are translated
 * against each other, so when any of them lacks a result, or the set of mods changes, all are converted again.
 *
 * On a real client start every mod is converted, problems or not, and a window asks what to do with those that have
 * problems ({@link Popup}). Servers, dry runs and tests never show a window: there {@code -Duc.loadAnyway=true} decides.
 * {@code -Duc.popupAnswer=load|without|quit} (with {@code load-remember} and {@code without-remember}) makes a dry run
 * behave as a client start with that answer.
 *
 * System properties: uc.cli (default: uc-cli.jar in the client folder, else next to the loader), uc.cache (default
 * <game directory>/.universalcraft/cache), uc.gameCache (game files for the engine, default <uc.cache>/game).
 */
final class Translator {
    private static void log(String s) { Main.log("translate: " + s); }
    private static void error(String s) { Main.error("translate: " + s); }

    /** One raw mod and what became of it: its verdict, and the converted jar when one was written. */
    static final class Raw {
        final Path file;
        final String sha;
        final ModJar info;
        String key;
        Verdict verdict;
        Path jar;

        Raw(Path file, String sha) {
            this(file, sha, ModJar.read(file));
        }

        Raw(Path file, String sha, ModJar info) {
            this.file = file;
            this.sha = sha;
            this.info = info;
        }

        String name() { return file.getFileName().toString(); }
    }

    static void run(Path gameDir, String version, ClientFiles files, EnvType env) throws IOException, InterruptedException {
        List<Path> paths = new ArrayList<>(), all = new ArrayList<>();
        Path mods = gameDir.resolve("mods");
        if (!Files.isDirectory(mods)) return;
        try (Stream<Path> s = Files.list(mods)) {
            for (Path p : s.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                all.add(p);
                try (ZipFile z = new ZipFile(p.toFile())) {
                    if (z.getEntry("fabric.mod.json") == null
                            && (ModJar.entry(z, "META-INF/mods.toml") != null || ModJar.entry(z, "META-INF/neoforge.mods.toml") != null || z.getEntry("mcmod.info") != null)) {
                        paths.add(p);
                    }
                } catch (IOException e) {
                    error(p.getFileName() + " is not a readable jar, NOT loaded: " + e.getMessage());
                }
            }
        }
        if (paths.isEmpty()) return;
        Path self;
        try { self = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()); } catch (Exception e) { throw new IOException(e); }
        String set = System.getProperty("uc.cli");
        Path cli = set != null ? Paths.get(set) : files.cli() != null ? files.cli() : self.resolveSibling("uc-cli.jar");
        if (!Files.isRegularFile(cli)) {
            error("missing converter " + cli + ": these mods are NOT converted or loaded: " + paths.stream().map(p -> p.getFileName().toString()).toList());
            return;
        }
        Path cache = Files.createDirectories(gameDir.resolve(System.getProperty("uc.cache", ".universalcraft/cache")).toAbsolutePath());
        Path game = Files.createDirectories(Paths.get(System.getProperty("uc.gameCache", cache.resolve("game").toString())));
        String uc = "uc" + Main.VERSION + "-" + sha256(cli).substring(0, 12);

        String answer = System.getProperty("uc.popupAnswer");
        boolean ask = env == EnvType.CLIENT && (!Main.dryRun() || answer != null);
        boolean anyway = Boolean.getBoolean("uc.loadAnyway");
        boolean force = ask || anyway;

        List<Raw> raw = new ArrayList<>();
        List<String> modShas = new ArrayList<>();
        for (Path p : paths) raw.add(new Raw(p, sha256(p)));
        for (Path p : all) modShas.add(sha256(p));
        Path neo = ensureNeoforge(raw, cli, cache);
        String setHash = setHash(uc, version, modShas, neo);

        boolean hit = true;
        for (Raw r : raw) {
            r.key = r.sha + "-" + uc + "-mc" + version;
            hit &= read(r, cache, setHash, force);
        }
        if (!hit) {
            Files.deleteIfExists(gameDir.resolve(SKIPPED)); // what it lists was about other jars
            convert(raw, cache, cli, neo, game, version, files, force, setHash, env == EnvType.CLIENT && !Main.dryRun());
        }
        else for (Raw r : raw) log("cache HIT " + r.name() + (r.jar == null ? " (not convertible)" : " -> " + r.jar.getFileName()));

        atRun(raw, gameDir);
        String neoWarning = missingNeoforgeWarnings(raw, neo, cli, cache);
        if (neoWarning != null) log("WARNING: " + neoWarning);
        List<Popup.Mod> verdicts = new ArrayList<>();
        for (Raw r : raw) verdicts.add(new Popup.Mod(r.name(), r.info.ids(), r.verdict));
        boolean troubled = raw.stream().anyMatch(r -> r.verdict.troubled());
        Popup.Choice choice = anyway ? Popup.Choice.LOAD_ANYWAY : Popup.Choice.WITHOUT;
        if (ask && troubled) choice = ask(gameDir, verdicts, all, raw, setHash, answer);
        if (choice == Popup.Choice.QUIT) {
            log("the user chose to quit");
            System.out.flush();
            System.exit(0);
        }
        Set<String> wanted = Popup.loaded(verdicts, choice);

        for (Raw r : raw) {
            Verdict v = r.verdict;
            if (!wanted.contains(r.name()) || r.jar == null) {
                error(r.name() + " is NOT loaded: " + (v.troubled() ? v.problems + " problem(s)" + (v.missing.isEmpty() ? "" : ", missing " + v.missing)
                        : "it needs a mod that is left out") + (v.report.isEmpty() ? "" : ". Full report: " + v.report)
                        + (env == EnvType.SERVER && v.troubled() ? ". To load it anyway, remove the # before -Duc.loadAnyway=true in user_jvm_args.txt" : ""));
                continue;
            }
            if (v.troubled()) {
                log("WARNING: loading " + r.name() + " ANYWAY, it has " + v.problems + " known problem(s). Full report: " + v.report);
                System.setProperty("uc.skipBroken", "true");
            }
            Main.addSharedMod(r.jar);
        }
    }

    /** Written by the game (ForcedMixinErrors): mod id, mixin, what happened. */
    private static final String SKIPPED = ".universalcraft/mixins-skipped.txt";

    private static void atRun(List<Raw> raw, Path gameDir) throws IOException {
        Path file = gameDir.resolve(SKIPPED);
        if (!Files.isRegularFile(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] f = line.split("\t");
            if (f.length < 3) continue;
            for (Raw r : raw) {
                if (r.info.ids().contains(f[0]) || f[0].equals(r.verdict.modId)) r.verdict.atRun.add(f[1] + " (" + f[2] + ")");
            }
        }
    }

    /** Takes the cached result of one mod; false when it has to be converted (again). */
    private static boolean read(Raw r, Path cache, String setHash, boolean force) throws IOException {
        Path file = cache.resolve(r.key + ".verdict");
        if (!Files.isRegularFile(file)) return false;
        Verdict v = Verdict.parse(Files.readAllLines(file, StandardCharsets.UTF_8));
        if (!v.set.equals(setHash)) return false;
        r.verdict = v;
        r.jar = null;
        if (!v.canLoad || v.problems > 0 && !force) return true;
        Path jar = cache.resolve(r.key + (v.problems > 0 ? "-anyway.jar" : ".jar"));
        if (!Files.isRegularFile(jar)) return false;
        r.jar = jar;
        return true;
    }

    /** NeoForge's library for the mods this loader converts (Create, Moonlight, Quark, Supplementaries, Zeta...). */
    private static final String NEOFORGE_GAME = "1.21.1";
    private static final String NEOFORGE_VERSION = "21.1.219";
    private static final String NEOFORGE_URL = "https://maven.neoforged.net/releases/net/neoforged/neoforge/"
            + NEOFORGE_VERSION + "/neoforge-" + NEOFORGE_VERSION + "-universal.jar";
    private static final String NEOFORGE_SHA256 = "a062142f38543701e3d4da385f19e8dd9d76d19625c204e9c0aca22ad491b4fd";

    /**
     * The NeoForge library: a file the user gave, or one the loader downloads into the cache when a NeoForge mod for
     * the supported game version needs it. A download checks the known SHA-256, so a partial or wrong file is not used.
     */
    static Path ensureNeoforge(List<Raw> raw, Path cli, Path cache) {
        return ensureNeoforge(raw, cli, cache, NEOFORGE_GAME, NEOFORGE_VERSION, NEOFORGE_URL, NEOFORGE_SHA256);
    }

    static Path ensureNeoforge(List<Raw> raw, Path cli, Path cache, String game, String version, String url, String sha256) {
        Path found = findNeoforge(cli, cache);
        if (found != null) return found;
        boolean needed = false;
        for (Raw r : raw) {
            if ("NeoForge".equals(r.info.loader()) && (game.equals(r.info.minecraft()) || r.info.minecraft().isEmpty())) {
                needed = true;
                break;
            }
        }
        if (!needed) return null;
        Path target = cache.resolve("neoforge.jar");
        try {
            log("downloading NeoForge " + version + " for Minecraft " + game + " from " + url);
            download(url, target, sha256);
            log("downloaded NeoForge " + version + " to " + target);
            return target;
        } catch (IOException | RuntimeException e) {
            error("could not download NeoForge " + version + " from " + url + ": " + e.getMessage()
                    + "; NeoForge mods may be missing parts");
            return null;
        }
    }

    static void download(String url, Path file, String expectedSha256) throws IOException {
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(30)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(2))
                .header("User-Agent", "UniversalCraft").GET().build();
        HttpResponse<byte[]> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while downloading " + url, e);
        }
        if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode() + " for " + url);
        byte[] data = response.body();
        String actual = sha256(data);
        if (!actual.equalsIgnoreCase(expectedSha256)) {
            throw new IOException("checksum mismatch for " + url + ": expected " + expectedSha256 + ", got " + actual);
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "neoforge", ".part");
        try {
            Files.write(tmp, data);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    static Path findNeoforge(Path cli, Path cache) {
        return findNeoforge(cli, cache, System.getProperty("uc.neoforge"));
    }

    static Path findNeoforge(Path cli, Path cache, String explicit) {
        if (explicit != null && !explicit.isEmpty()) {
            Path p = Paths.get(explicit);
            if (Files.isRegularFile(p)) return p;
        }
        Path beside = cli.toAbsolutePath().resolveSibling("neoforge.jar");
        if (Files.isRegularFile(beside)) return beside;
        Path cached = cache.resolve("neoforge.jar");
        return Files.isRegularFile(cached) ? cached : null;
    }

    static String setHash(String uc, String version, List<String> allModShas, Path neoforge) throws IOException {
        StringBuilder shas = new StringBuilder(uc).append(version);
        for (String sha : allModShas) shas.append(sha);
        shas.append("|neoforge=").append(neoforge != null && Files.isRegularFile(neoforge) ? sha256(neoforge) : "none");
        return hash(shas.toString());
    }

    static String missingNeoforgeWarnings(List<Raw> raw, Path neo, Path cli, Path cache) {
        if (neo != null) return null;
        List<String> troubledNeo = new ArrayList<>();
        for (Raw r : raw) {
            if ("NeoForge".equals(r.info.loader()) && r.verdict != null && r.verdict.troubled()) {
                troubledNeo.add(r.name());
                r.verdict.warnings.add(missingNeoforgeMessage(List.of(r.name()), cli, cache));
            }
        }
        return troubledNeo.isEmpty() ? null : missingNeoforgeMessage(troubledNeo, cli, cache);
    }

    static String missingNeoforgeMessage(List<String> mods, Path cli, Path cache) {
        return "optional neoforge.jar not found for NeoForge mod(s) " + String.join(", ", mods)
                + "; they may be missing parts. Place neoforge.jar beside " + cli.getFileName() + " or in " + cache
                + ", or pass -Duc.neoforge=<path>.";
    }

    private static void convert(List<Raw> raw, Path cache, Path cli, Path neo, Path game, String version, ClientFiles files, boolean force, String setHash, boolean showLoading)
            throws IOException, InterruptedException {
        Path done = cache.resolve("loading-" + UUID.randomUUID() + ".done");
        Process loading = showLoading ? loadingWindow(done, cache) : null;
        Path out = Files.createDirectories(cache.resolve("tmp-" + System.nanoTime()));
        Path report = cache.resolve("convert-" + System.currentTimeMillis() + ".txt");
        log("converting " + raw.size() + " mod(s) in a child JVM for " + version + " (report " + report.getFileName() + ")");
        long t0 = System.nanoTime();
        int code;
        try {
            code = runConverter(raw, cli, neo, game, version, files, force, out, report, "2G");
            if (code != 0 && Files.readString(report, StandardCharsets.UTF_8).contains("OutOfMemoryError")) {
                log("converter ran out of heap at 2G; retrying once with 3G");
                try (Stream<Path> s = Files.walk(out)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
                out = Files.createDirectories(cache.resolve("tmp-" + System.nanoTime()));
                report = cache.resolve("convert-" + System.currentTimeMillis() + "-retry.txt");
                code = runConverter(raw, cli, neo, game, version, files, force, out, report, "3G");
            }
        } finally {
            Files.writeString(done, "done\n", StandardCharsets.UTF_8);
            if (loading != null && !loading.waitFor(3, TimeUnit.SECONDS)) loading.destroy();
            Files.deleteIfExists(done);
        }
        log("converter finished in " + (System.nanoTime() - t0) / 1_000_000 + " ms, exit " + code);
        for (Raw r : raw) {
            r.jar = null;
            Path verdict = out.resolve("uc-" + r.name() + ".verdict");
            if (!Files.isRegularFile(verdict)) {
                // Without a verdict (no network, crash, out of memory) the next launch tries again.
                error("could not convert " + r.name() + " (converter exit " + code + "). Full report: " + report);
                r.verdict = Verdict.parse(List.of("failed", "problems\t1", "canLoad\tfalse", "report\t" + report));
                continue;
            }
            List<String> lines = new ArrayList<>(Files.readAllLines(verdict, StandardCharsets.UTF_8));
            lines.add("set\t" + setHash);
            lines.add("report\t" + report);
            r.verdict = Verdict.parse(lines);
            Path conv = out.resolve("uc-" + r.name());
            if (Files.isRegularFile(conv)) {
                Path dst = cache.resolve(r.key + (r.verdict.problems > 0 ? "-anyway.jar" : ".jar"));
                Files.move(conv, dst, StandardCopyOption.REPLACE_EXISTING);
                r.jar = dst;
                log("converted " + r.name() + " (" + r.verdict.problems + " problem(s)) -> cached " + dst.getFileName());
            } else {
                log(r.name() + ": " + r.verdict.problems + " problem(s), no jar written");
            }
            Files.write(cache.resolve(r.key + ".verdict"), lines, StandardCharsets.UTF_8);
        }
        try (Stream<Path> s = Files.walk(out)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
    }

    private static int runConverter(List<Raw> raw, Path cli, Path neo, Path game, String version, ClientFiles files,
                                    boolean force, Path out, Path report, String heap) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>(List.of(Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                "-Xmx" + heap, "-XX:+UseSerialGC", "-Djava.awt.headless=true", "-jar", cli.toString(), "--cache", game.toString(), "--target", version, "--out", out.toString()));
        if (force) cmd.add("--force");
        if (neo != null && Files.isRegularFile(neo)) { cmd.add("--neoforge"); cmd.add(neo.toAbsolutePath().toString()); }
        for (Path w : files.fabricApi()) { cmd.add("--with"); cmd.add(w.toAbsolutePath().toString()); }
        for (Raw r : raw) cmd.add(r.file.toAbsolutePath().toString());
        return new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(report.toFile()).start().waitFor();
    }

    private static Process loadingWindow(Path done, Path dir) {
        try {
            Path bin = Paths.get(System.getProperty("java.home"), "bin");
            Path java = Files.isRegularFile(bin.resolve("javaw.exe")) ? bin.resolve("javaw.exe") : bin.resolve("java");
            Path self = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return new ProcessBuilder(java.toString(), "-Xmx256M", "-cp", self.toString(), PopupWindow.class.getName(), "--snake", done.toString())
                    .redirectErrorStream(true).redirectOutput(dir.resolve("loading-window.txt").toFile()).start();
        } catch (Exception e) {
            log("could not open loading window: " + e.getMessage());
            return null;
        }
    }

    /** The remembered answer, else the window's. Without a window: start without the mods that have problems. */
    private static Popup.Choice ask(Path gameDir, List<Popup.Mod> verdicts, List<Path> all, List<Raw> raw, String setHash, String answer)
            throws IOException, InterruptedException {
        Path dir = Files.createDirectories(gameDir.resolve(".universalcraft"));
        Popup.Model model = Popup.model(verdicts, all.stream().map(ModJar::read).toList());
        Path text = dir.resolve("popup-model.txt");
        Files.write(text, model.lines(), StandardCharsets.UTF_8);

        StringBuilder found = new StringBuilder(setHash);
        for (Raw r : raw) {
            Verdict v = r.verdict;
            found.append(v.problems).append(v.canLoad).append(v.missing).append(v.ranges.values()).append(v.leftOut).append(v.optional).append(v.atRun).append(v.warnings);
        }
        String key = hash(found.toString());
        Path memory = dir.resolve("popup-answer.txt");
        Popup.Choice before = Files.isRegularFile(memory) ? Popup.remembered(Files.readString(memory), key) : null;
        if (before != null) {
            log("remembered answer for these mods: " + before);
            return before;
        }
        int exit = answer != null ? switch (answer) {
            case "load" -> 10;
            case "load-remember" -> 20;
            case "without" -> 11;
            case "without-remember" -> 21;
            default -> 12;
        } : window(text, dir);
        Popup.Choice choice = Popup.choice(exit);
        if (choice == null) {
            error("no window could be shown (exit " + exit + "): starting without the mods that have problems. See " + text);
            return Popup.Choice.WITHOUT;
        }
        log("answer to the start-up window: " + choice);
        if (Popup.remember(exit)) Files.writeString(memory, key + "\t" + choice.name() + "\n");
        return choice;
    }

    private static int window(Path text, Path dir) throws IOException, InterruptedException {
        Path bin = Paths.get(System.getProperty("java.home"), "bin");
        Path java = Files.isRegularFile(bin.resolve("javaw.exe")) ? bin.resolve("javaw.exe") : bin.resolve("java");
        Path self;
        try { self = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()); } catch (Exception e) { throw new IOException(e); }
        log("asking in a window what to do with the mods that have problems");
        System.out.flush();
        return new ProcessBuilder(java.toString(), "-Xmx256M", "-cp", self.toString(), PopupWindow.class.getName(), text.toString())
                .redirectErrorStream(true).redirectOutput(dir.resolve("popup-window.txt").toFile()).start().waitFor();
    }

    private static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256(Path p) throws IOException {
        try (InputStream in = Files.newInputStream(p)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
