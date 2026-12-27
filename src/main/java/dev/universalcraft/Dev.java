package dev.universalcraft;

import dev.universalcraft.core.Converter;
import dev.universalcraft.core.Game;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Developer tools for writing rules.
 * <pre>
 * names CACHE VERSION REGEX              game members whose Mojang or intermediary form matches
 * forge-audit CACHE VERSION FORGE_REF_FOLDER OUT_FOLDER MODS...   checks the SRG remap, lists the Forge API used
 * survey CACHE WITH_FOLDER OUT MODS...   converts every jar and ranks blockers by how many mods hit them
 * renames CACHE OLD NEW                  classes Mojang renamed; checked against intermediary where both have it
 * port CACHE FROM TO IN.jar OUT.jar       rebuilds this mod for another target; used by the build
 * rules CACHE VERSION                    checks the signatures of all rules and shims against a target version
 * </pre>
 */
public final class Dev {
    public static void main(String[] args) throws IOException {
        Path cache = Path.of(args[1]);
        if (args[0].equals("forge-audit")) {
            dev.universalcraft.core.ForgeAudit.run(cache, args[2], Path.of(args[3]), Path.of(args[4]),
                    args.length < 6 ? List.of() : Stream.of(args).skip(5).map(Path::of).toList());
        } else if (args[0].equals("rules")) {
            List<String> bad = dev.universalcraft.core.RuleCheck.run(new Game(args[2], cache));
            bad.forEach(System.out::println);
            System.out.println(bad.size() + " problems");
        } else if (args[0].equals("names")) names(new Game(args[2], cache), Pattern.compile(args[3]));
        else if (args[0].equals("renames")) dev.universalcraft.core.RenameCheck.main(args);
        else if (args[0].equals("port")) dev.universalcraft.core.Port.main(args);
        else survey(cache, Path.of(args[2]), Path.of(args[3]), List.of(args).subList(4, args.length), System.getProperty("target", Converter.BUILT_FOR));
    }

    private static void names(Game game, Pattern wanted) throws IOException {
        Game.Mojang m = game.mojang();
        Set<String> out = new TreeSet<>();
        m.toIntermediary().classes.forEach((named, inter) -> out.add(inter + "   =   " + named));
        m.toIntermediary().methods.forEach((owner, map) -> map.forEach((key, inter) ->
                out.add(m.toIntermediary().classes.get(owner) + "." + inter + "   =   " + owner + "." + key)));
        m.toIntermediary().fields.forEach((owner, map) -> map.forEach((key, inter) ->
                out.add(m.toIntermediary().classes.get(owner) + "." + inter + "   =   " + owner + "." + key)));
        out.stream().filter(s -> wanted.matcher(s).find()).forEach(System.out::println);
    }

    /**
     * Rules and shims that only the jar built for a target carries (fabric-26's own rules, shims and renames) are
     * missing from a jar built for another one, which then reports problems that the right jar has solved: cloth-config
     * 1.21.8 shows 246 instead of 17 when the 1.21.10 jar converts it to 26.4. Set -Duniversalcraft.otherTarget=true to
     * do it anyway.
     *
     * @return why the target is refused, or null
     */
    static String wrongTarget(String target) {
        if (target.startsWith(Converter.BUILT_FOR) || Boolean.getBoolean("universalcraft.otherTarget")) return null;
        return "this jar is built for " + Converter.BUILT_FOR + " and lacks the rules and shims for " + target
                + "; use the jar built for " + target + " (or -Duniversalcraft.otherTarget=true)";
    }

    private static void survey(Path cache, Path with, Path out, List<String> inputs, String target) throws IOException {
        String wrong = wrongTarget(target);
        if (wrong != null) throw new IllegalArgumentException(wrong);
        Map<String, Set<String>> hits = new TreeMap<>();
        List<byte[]> provided = new java.util.ArrayList<>();
        for (Path p : jars(with)) provided.add(Files.readAllBytes(p));
        Converter converter = new Converter(target, cache, Set.of(), provided);
        StringBuilder text = new StringBuilder();
        int ok = 0, total = 0;
        for (String input : inputs) {
            // Forge and NeoForge mods in one folder may need each other.
            Map<String, byte[]> forge = new TreeMap<>();
            for (Path jar : jars(Path.of(input))) {
                if (Path.of(input).getFileName().toString().matches("(neo)?forge.*")) forge.put(jar.getFileName().toString(), Files.readAllBytes(jar));
            }
            Map<String, Converter.Result> together = converter.convertAll(forge, f -> false);
            for (Path jar : jars(Path.of(input))) {
                String name = jar.getFileName().toString();
                total++;
                try {
                    var report = (together.containsKey(name) ? together.get(name) : converter.convert(name, Files.readAllBytes(jar), false)).report();
                    if (report.ok()) ok++;
                    text.append(report.ok() ? "OK      " : "BLOCKED ").append(report.blockers.size()).append('\t').append(name).append('\n');
                    for (String b : report.blockers) {
                        String key = b.replaceAll(" \\(used by .*| \\(in .*| \\(extended by .*", "").replaceAll("mixin \\S+", "mixin");
                        hits.computeIfAbsent(key, k -> new TreeSet<>()).add(name);
                    }
                } catch (IOException | RuntimeException e) {
                    text.append("ERROR   ").append(name).append('\t').append(e).append('\n');
                }
            }
        }
        text.insert(0, ok + " of " + total + " convertible\n");
        text.append("\n# mods hit, blocker\n");
        hits.entrySet().stream().sorted((a, b) -> b.getValue().size() - a.getValue().size())
                .forEach(e -> text.append(e.getValue().size()).append('\t').append(e.getKey()).append('\n'));
        Files.writeString(out, text);
        System.out.println(ok + " of " + total + " convertible; details in " + out);
    }

    private static List<Path> jars(Path p) throws IOException {
        if (!Files.isDirectory(p)) return List.of(p);
        try (Stream<Path> s = Files.list(p)) {
            return s.filter(f -> f.toString().endsWith(".jar")).sorted().toList();
        }
    }
}