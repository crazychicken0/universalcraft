package dev.universalcraft;

import dev.universalcraft.core.Converter;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * Converts jars dropped in {@code <game folder>/universalcraft} into the mods folder. Fabric has already chosen
 * which mods to load by this point, so new conversions need one restart, which this requests by stopping the launch.
 */
public final class PreLaunch implements PreLaunchEntrypoint {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    @Override
    public void onPreLaunch() {
        List<String> converted;
        try {
            converted = run(FabricLoader.getInstance());
        } catch (IOException e) {
            LOG.error("Could not convert mods; continuing without them", e);
            return;
        }
        if (!converted.isEmpty()) {
            throw new RuntimeException("Not a crash: UniversalCraft converted " + String.join(", ", converted)
                    + ". Start the game again to load them.");
        }
    }

    private static List<String> run(FabricLoader loader) throws IOException {
        Path inbox = Files.createDirectories(loader.getGameDir().resolve("universalcraft"));
        Path forced = Files.createDirectories(inbox.resolve("force"));
        Path mods = Files.createDirectories(loader.getGameDir().resolve("mods"));
        String target = loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();

        List<Path> pending = new ArrayList<>();
        for (Path dir : List.of(inbox, forced)) {
            try (Stream<Path> s = Files.list(dir)) {
                for (Path in : s.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                    if (!upToDate(mods.resolve(Converter.outputName(in)), Converter.fingerprint(Files.readAllBytes(in), target))) pending.add(in);
                }
            }
        }
        if (pending.isEmpty()) return List.of();

        LOG.info("Converting {} mod(s) for Fabric {}; the first run downloads game files", pending.size(), target);
        Set<String> ids = new HashSet<>();
        for (ModContainer m : loader.getAllMods()) ids.add(m.getMetadata().getId());
        Converter converter = new Converter(target, inbox.resolve("cache"), ids, List.of());
        List<String> converted = new ArrayList<>();
        StringBuilder reports = new StringBuilder();
        // Forge and NeoForge mods can depend on each other, so they are converted in one go.
        Map<String, byte[]> forge = new LinkedHashMap<>();
        Set<String> force = new HashSet<>();
        for (Path in : pending) {
            if (in.getParent().equals(forced)) force.add(in.getFileName().toString());
            try (ZipFile zip = new ZipFile(in.toFile())) {
                if (zip.getEntry("META-INF/mods.toml") != null || zip.getEntry("META-INF/neoforge.mods.toml") != null) forge.put(in.getFileName().toString(), Files.readAllBytes(in));
            } catch (IOException e) {
                LOG.debug("Not a readable jar: {}", in, e); // reported below
            }
        }
        Map<String, Converter.Result> together = Map.of();
        try {
            together = converter.convertAll(forge, force::contains);
        } catch (IOException | RuntimeException e) {
            LOG.error("Could not convert the Forge mods together; trying them one by one", e);
        }
        for (Path in : pending) {
            try {
                Converter.Result r = together.get(in.getFileName().toString());
                if (r == null) r = converter.convert(in.getFileName().toString(), Files.readAllBytes(in), in.getParent().equals(forced));
                reports.append(r.report()).append('\n');
                if (r.jar() == null) {
                    LOG.warn("{}", r.report());
                } else {
                    Files.write(mods.resolve(Converter.outputName(in)), r.jar());
                    converted.add(in.getFileName().toString());
                    LOG.info("{}", r.report());
                }
            } catch (IOException | RuntimeException e) {
                // One unreadable jar must not stop the others or the game.
                LOG.error("Failed to convert {}", in, e);
                reports.append(in.getFileName()).append(": failed: ").append(e).append("\n\n");
            }
        }
        Files.write(inbox.resolve("report.txt"), reports.toString().getBytes(StandardCharsets.UTF_8));
        return converted;
    }

    private static boolean upToDate(Path out, String fingerprint) {
        if (!Files.exists(out)) return false;
        try (ZipFile zip = new ZipFile(out.toFile())) {
            var entry = zip.getEntry("fabric.mod.json");
            return entry != null && new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8).contains(fingerprint);
        } catch (IOException e) {
            return false;
        }
    }
}
