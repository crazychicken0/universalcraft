package dev.universalcraft;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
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

    private StandInPath() { }

    static void add() {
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
            if (classes.isEmpty()) return;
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
            LoggerFactory.getLogger("UniversalCraft").warn("{} missing classes of forced mods have empty stand-ins", classes.size());
        } catch (IOException e) {
            LoggerFactory.getLogger("UniversalCraft").error("Could not add the stand-ins of forced mods", e);
        }
    }
}
