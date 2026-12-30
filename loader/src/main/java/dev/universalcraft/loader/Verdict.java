package dev.universalcraft.loader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the converter found about one mod ({@code Report.verdict()} in the engine): one fact per line, tab separated.
 * The loader adds the lines {@code set} (the mods it was converted beside) and {@code report} (the full report), and
 * keeps the whole file beside the cached jar, so that a cache hit can say the same things.
 */
final class Verdict {
    record Range(String id, String needed, String found) { }

    String modId = "", name = "", set = "", report = "";
    int problems;
    boolean canLoad = true, failed;
    final List<String> requires = new ArrayList<>(), missing = new ArrayList<>(), leftOut = new ArrayList<>(), optional = new ArrayList<>();
    final Map<String, Range> ranges = new LinkedHashMap<>();
    /** Mixins that failed or found no place when the game last ran; not part of the cached verdict. */
    final List<String> atRun = new ArrayList<>();
    /** Loader-side warnings for this start (e.g. optional neoforge.jar absent); not part of the cached verdict. */
    final List<String> warnings = new ArrayList<>();

    static Verdict parse(List<String> lines) {
        Verdict v = new Verdict();
        for (String line : lines) {
            String[] f = line.split("\t", -1);
            String a = f.length > 1 ? f[1] : "";
            switch (f[0]) {
                case "mod" -> { v.modId = a; v.name = f.length > 2 ? f[2] : a; }
                case "problems" -> v.problems = Integer.parseInt(a);
                case "canLoad" -> v.canLoad = Boolean.parseBoolean(a);
                case "requires" -> v.requires.add(a);
                case "missing" -> v.missing.add(a);
                case "range" -> { if (f.length > 3) v.ranges.put(a, new Range(a, f[2], f[3])); }
                case "leftout" -> v.leftOut.add(a);
                case "optional" -> v.optional.add(a);
                case "failed" -> v.failed = true;
                case "set" -> v.set = a;
                case "report" -> v.report = a;
                default -> { }
            }
        }
        return v;
    }

    boolean troubled() {
        return problems > 0 || !canLoad;
    }
}
