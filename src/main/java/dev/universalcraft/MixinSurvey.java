package dev.universalcraft;

import dev.universalcraft.core.Converter;
import dev.universalcraft.core.Report;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Developer tool: what stops mixins, by cause and by mod. Looks into bundled NeoForge mods as well.
 * <pre>MixinSurvey CACHE WITH_FOLDER OUT MODS...</pre>
 */
public final class MixinSurvey {
    private static final String[][] CAUSES = {
            {"targets missing class", "target class gone"}, {"targets the NeoForge class", "targets NeoForge itself"},
            {"injects into missing method", "target method gone or changed"}, {"needs missing method", "shadowed or overwritten method gone"},
            {"invokes missing method", "invoker method gone"}, {"shadows missing field", "shadow field gone"},
            {"accesses missing field", "accessor field gone"}, {"hooks occurrence", "instruction (@At) gone"},
            {"hooks an ", "instruction (@At) gone"}, {"expects a different signature", "handler parameters no longer fit"},
            {"captures local", "captured locals changed"}, {"local variable by its source name", "local variable by name"}};

    public static void main(String[] args) throws IOException {
        List<byte[]> provided = new ArrayList<>();
        for (Path p : jars(Path.of(args[1]))) provided.add(Files.readAllBytes(p));
        Converter converter = new Converter("1.21.10", Path.of(args[0]), Set.of(), provided);
        Map<String, Integer> causes = new TreeMap<>();
        Map<String, Set<String>> mods = new TreeMap<>();
        StringBuilder text = new StringBuilder();
        for (String input : List.of(args).subList(3, args.length)) {
            for (Path jar : jars(Path.of(input))) {
                for (var e : bundled(jar.getFileName().toString(), Files.readAllBytes(jar)).entrySet()) {
                    Report r;
                    try {
                        r = converter.convert(e.getKey(), e.getValue(), false).report();
                    } catch (IOException | RuntimeException x) {
                        text.append("ERROR ").append(e.getKey()).append(' ').append(x).append('\n');
                        x.printStackTrace();
                        continue;
                    }
                    List<String> bad = r.blockers.stream().filter(b -> b.startsWith("mixin ")).toList();
                    text.append(bad.size()).append(" of ").append(r.blockers.size()).append("  ").append(r.title).append('\n');
                    for (String b : bad) {
                        String cause = "other";
                        for (String[] c : CAUSES) {
                            if (b.contains(c[0])) {
                                cause = c[1];
                                break;
                            }
                        }
                        causes.merge(cause, 1, Integer::sum);
                        mods.computeIfAbsent(cause, k -> new TreeSet<>()).add(e.getKey());
                        text.append("    [").append(cause).append("] ").append(b).append('\n');
                    }
                    r.warnings.stream().filter(b -> b.contains("mixin")).forEach(b -> text.append("    (warning) ").append(b).append('\n'));
                }
            }
        }
        StringBuilder head = new StringBuilder("problems, mods, cause\n");
        causes.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(e ->
                head.append(e.getValue()).append('\t').append(mods.get(e.getKey()).size()).append('\t').append(e.getKey()).append('\n'));
        System.out.print(head);
        Files.writeString(Path.of(args[2]), head.append('\n').append(text));
    }

    private static Map<String, byte[]> bundled(String name, byte[] jar) throws IOException {
        Map<String, byte[]> out = new TreeMap<>();
        boolean mod = false;
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                mod |= e.getName().equals("META-INF/neoforge.mods.toml") || e.getName().equals("fabric.mod.json");
                if (e.getName().startsWith("META-INF/jarjar/") && e.getName().endsWith(".jar")) {
                    out.putAll(bundled(name + "!" + e.getName().substring(e.getName().lastIndexOf('/') + 1), in.readAllBytes()));
                }
            }
        }
        if (mod) out.put(name, jar);
        return out;
    }

    private static List<Path> jars(Path p) throws IOException {
        if (!Files.isDirectory(p)) return List.of(p);
        try (Stream<Path> s = Files.list(p)) {
            return s.filter(f -> f.toString().endsWith(".jar")).sorted().toList();
        }
    }
}
