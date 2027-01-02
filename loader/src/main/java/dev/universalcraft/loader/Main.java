package dev.universalcraft.loader;

import net.fabricmc.api.EnvType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * UniversalCraft loader entry point (component mainClass). UniversalCraft is the host: it owns the launch, the class
 * path and the class loader. The Fabric layer runs on Fabric Loader's code, used as a library.
 *
 * On the client the launcher puts the client jar and Mojang's libraries on java.class.path and passes the game
 * arguments to this main; they are forwarded to the game. They hold the access token: never print them.
 *
 * System properties:
 *   uc.server   the vanilla server jar (bundler) to start; its presence selects the server side
 *   uc.side     client|server (default: server if uc.server is set, else client)
 *   uc.runtime  the UC host runtime jar (default: uc-runtime.jar next to the loader jar)
 *   uc.home     UniversalCraft's files, per game version: <home>/<version>/uc-cli.jar and <home>/<version>/mods/*.jar
 *               (UniversalCraft and Fabric API). Default: unpacked from the loader jar into
 *               <game folder>/.universalcraft/loader/<loader version>.
 *   uc.dryRun   do everything up to the game's main method, check it, log a summary and exit
 */
public final class Main {
    public static final String VERSION = version();

    /** Written into the jar by the build (version.txt). */
    private static String version() {
        try (java.io.InputStream in = Main.class.getResourceAsStream("version.txt")) {
            return in == null ? "dev" : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
        } catch (java.io.IOException e) {
            return "dev";
        }
    }
    static void log(String s) { System.out.println("[UC-LOADER] " + s); }
    static void error(String s) { System.out.println("[UC-LOADER] ERROR: " + s); }

    /** Stops the launch with a line the user can find in the launcher's log. */
    static RuntimeException fail(String s) {
        error(s);
        System.out.flush();
        System.exit(1);
        return new IllegalStateException(s);
    }

    static boolean dryRun() { return Boolean.getBoolean("uc.dryRun") || deepDryRun(); }
    /** -Duc.dryRun=deep: the dry run also starts the game's registries and runs the mods' entrypoints. */
    static boolean deepDryRun() { return "deep".equals(System.getProperty("uc.dryRun")); }

    public static void main(String[] args) throws Exception {
        if (dryRun()) { // a dry run must never open a window or a dialog
            System.setProperty("java.awt.headless", "true");
            System.setProperty("fabric.noGui", "true");
        }
        log("UniversalCraft loader " + VERSION + " on Java " + System.getProperty("java.version") + " (host: UniversalCraft)");
        if (Runtime.version().feature() < 21) throw fail("Java " + Runtime.version().feature() + " is too old; Minecraft 26 needs Java 25");
        String server = System.getProperty("uc.server");
        EnvType env = "client".equals(System.getProperty("uc.side", server != null ? "server" : "client")) ? EnvType.CLIENT : EnvType.SERVER;
        if (server != null) System.setProperty("fabric.gameJarPath", Paths.get(server).toAbsolutePath().toString());

        Path self = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path runtime = Paths.get(System.getProperty("uc.runtime", self.resolveSibling("uc-runtime.jar").toString())).toAbsolutePath();
        if (Files.isRegularFile(runtime)) {
            addMod(runtime);
            log("host checks: " + runtime.getFileName());
        }
        System.setProperty("fabric.systemLibraries", self.toAbsolutePath().toString());
        System.setProperty("uc.version", VERSION);

        new UcLauncher(env).launch(args);
        // The client's main returns once the game has shut down. A mod's non-daemon thread would then hold the process
        // until the game's shutdown watchdog kills it and reports a crash. The server's main returns with it running.
        if (env == EnvType.CLIENT) System.exit(0);
    }

    static void addMod(Path jar) {
        append("fabric.addMods", jar);
    }

    /** A converted or UniversalCraft mod: a server's players need it too (the mod reads this list). */
    static void addSharedMod(Path jar) {
        addMod(jar);
        append("uc.sharedJars", jar);
    }

    private static void append(String property, Path jar) {
        String all = System.getProperty(property);
        System.setProperty(property, all == null || all.isEmpty() ? jar.toString() : all + java.io.File.pathSeparator + jar);
    }
}
