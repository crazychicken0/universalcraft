package dev.universalcraft;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Makes the stand-ins of forced mods loadable under Fabric Loader, as the UniversalCraft loader does by itself: they are
 * gathered into one jar at the end of the class path, so that a real class of the same name is always found first.
 */
final class StandInPath {
    private static final String FOLDER = "META-INF/universalcraft/standins";
    private static boolean added;

    private StandInPath() { }

    /**
     * Client classes that code both sides load names, stood in for on a server: 26.4 moved BlockAndTintGetter among
     * them, and a call translated to take a common type makes the game's verifier look a client class's parents up.
     * Each is empty, with the parent the real one has.
     */
    private static void serverSide(Map<String, byte[]> classes) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER
                || FabricLoader.getInstance().getAllMods().stream().noneMatch(m -> m.getMetadata().containsCustomValue("universalcraft:neoforge"))) return;
        standIn(classes, "net/minecraft/client/renderer/block/BlockAndTintGetter", "net/minecraft/world/level/BlockAndLightGetter", true);
        standIn(classes, "net/minecraft/client/player/AbstractClientPlayer", "net/minecraft/world/entity/player/Player", false);
        standIn(classes, "net/minecraft/client/player/LocalPlayer", "net/minecraft/client/player/AbstractClientPlayer", false);
        standIn(classes, "net/minecraft/client/multiplayer/ClientLevel", "net/minecraft/world/level/Level", false);
    }

    private static void standIn(Map<String, byte[]> classes, String name, String parent, boolean isInterface) {
        ClassLoader loader = StandInPath.class.getClassLoader();
        String top = parent.startsWith("net/minecraft/client/") ? "net/minecraft/world/entity/player/Player" : parent;
        if (loader.getResource(name + ".class") != null || loader.getResource(top + ".class") == null) return;
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | (isInterface ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : Opcodes.ACC_ABSTRACT), name, null,
                isInterface ? "java/lang/Object" : parent, isInterface ? new String[] {parent} : null);
        w.visitEnd();
        classes.put(name + ".class", w.toByteArray());
    }
    static synchronized void add() {
        if (added) return;
        try {
            Map<String, byte[]> classes = new TreeMap<>();
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                Path folder = mod.findPath(FOLDER).orElse(null);
                if (folder == null) continue;
                List<Path> files;
                try (Stream<Path> s = Files.walk(folder)) {
                    files = s.filter(Files::isRegularFile).toList();
                }
                for (Path file : files) classes.putIfAbsent(folder.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file));
            }
            int standIns = classes.size();
            serverSide(classes);
            if (classes.isEmpty()) {
                added = true;
                return;
            }
            Path cache = Files.createDirectories(FabricLoader.getInstance().getGameDir().resolve("universalcraft").resolve("cache"));
            Path jar = cache.resolve("standins.jar");
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
                for (var e : classes.entrySet()) {
                    out.putNextEntry(new ZipEntry(e.getKey()));
                    out.write(e.getValue());
                    out.closeEntry();
                }
            }
            FabricLauncherBase.getLauncher().addToClassPath(jar);
            added = true;
            if (standIns > 0) LoggerFactory.getLogger("UniversalCraft").warn("{} missing classes of forced mods have empty stand-ins", standIns);
        } catch (IOException e) {
            LoggerFactory.getLogger("UniversalCraft").error("Could not add the stand-ins of forced mods", e);
        }
    }
}
