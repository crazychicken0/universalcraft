package dev.universalcraft;

import dev.universalcraft.core.Converter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Command-line converter. Exit code 0 if everything converted, 1 if anything was blocked, 2 on bad usage. */
public final class Cli {
    private static final String USAGE = """
            Usage: java -jar universalcraft-cli.jar [options] <mod.jar>...
              --target <version>  Minecraft version to convert to (default: the one this jar is built for)
              --out <folder>      where converted jars go (default: converted)
              --with <path>       a jar, or folder of jars, that will also be installed (e.g. Fabric API); repeatable
              --cache <folder>    download cache (default: ~/.universalcraft)
              --neoforge <jar>    a NeoForge jar to take missing NeoForge classes from, for mods of its game version
              --neoforge-library <jar>
                                  a library NeoForge includes (night-config), with --neoforge; may be repeated
              --force             write the jar even if problems were found; expect crashes""";

    public static void main(String[] args) throws IOException {
        String target = Converter.BUILT_FOR;
        Path out = Path.of("converted");
        Path cache = Path.of(System.getProperty("user.home"), ".universalcraft");
        boolean force = false;
        Path neoforge = null;
        List<Path> libraries = new ArrayList<>();
        List<Path> with = new ArrayList<>(), inputs = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            boolean takesValue = Set.of("--target", "--out", "--cache", "--with", "--neoforge", "--neoforge-library").contains(args[i]);
            if (takesValue && i + 1 == args.length) usage(args[i] + " needs a value");
            switch (args[i]) {
                case "--target" -> target = args[++i];
                case "--out" -> out = Path.of(args[++i]);
                case "--cache" -> cache = Path.of(args[++i]);
                case "--with" -> with.addAll(jars(Path.of(args[++i])));
                case "--neoforge" -> neoforge = Path.of(args[++i]);
                case "--neoforge-library" -> libraries.add(Path.of(args[++i]));
                case "--force" -> force = true;
                default -> {
                    if (args[i].startsWith("-")) usage("unknown option " + args[i]);
                    inputs.add(Path.of(args[i]));
                }
            }
        }
        if (inputs.isEmpty()) usage("no mod given");
        String wrong = Dev.wrongTarget(target);
        if (wrong != null) usage(wrong);
        List<byte[]> provided = new ArrayList<>();
        for (Path p : with) provided.add(Files.readAllBytes(p));
        Converter converter = new Converter(target, cache, Set.of(), provided);
        if (neoforge != null) {
            converter.carryNeoForge(Files.readAllBytes(neoforge));
            for (Path library : libraries) converter.carryNeoForgeLibrary(Files.readAllBytes(library));
        }
        Files.createDirectories(out);
        boolean allOk = true;
        Map<String, byte[]> jars = new LinkedHashMap<>();
        for (Path in : inputs) jars.put(in.getFileName().toString(), Files.readAllBytes(in));
        boolean always = force;
        Map<String, Converter.Result> results = converter.convertAll(jars, f -> always);
        for (Path in : inputs) {
            Converter.Result r = results.get(in.getFileName().toString());
            System.out.print(r.report());
            Files.writeString(out.resolve(Converter.outputName(in) + ".verdict"), r.report().verdict());
            if (r.jar() == null) {
                allOk = false;
                continue;
            }
            Path file = out.resolve(Converter.outputName(in));
            Files.write(file, r.jar());
            System.out.println("  wrote " + file.toAbsolutePath());
        }
        System.exit(allOk ? 0 : 1);
    }

    private static List<Path> jars(Path p) throws IOException {
        if (!Files.isDirectory(p)) return List.of(p);
        try (Stream<Path> s = Files.list(p)) {
            return s.filter(f -> f.toString().endsWith(".jar")).toList();
        }
    }

    private static void usage(String problem) {
        System.err.println(problem + "\n" + USAGE);
        System.exit(2);
    }
}
