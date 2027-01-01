package dev.universalcraft.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Why a mod can or cannot be converted. Any blocker means nothing is written unless forced. */
public final class Report {
    public final Set<String> blockers = new LinkedHashSet<>();
    public final Set<String> warnings = new LinkedHashSet<>();
    public String title = "";
    /** The game files to compare against could not be fetched: this says nothing about the mod, so nobody may remember it. */
    public boolean unavailable;
    /** What a forced conversion has to leave out for the game to start: mixin class -> member (name and descriptor) -> how. */
    final Map<String, Map<String, ForcedMixins.Fix>> broken = new TreeMap<>();

    /** {@code member} is empty when the whole mixin is meant. The most drastic fix wins. */
    void broken(String mixin, String member, ForcedMixins.Fix fix) {
        broken.computeIfAbsent(mixin, k -> new TreeMap<>()).merge(member, fix, (a, b) -> a.compareTo(b) <= 0 ? a : b);
    }

    /** A mod it needs is not there (or only for another loader or game version): forcing cannot help with that. */
    boolean missingMod;

    void missingMod(String id) {
        blockers.add("requires the mod '" + id + "'; convert both at once or supply it");
        missingMod = true;
        missing.add(id);
    }

    /** The mod's id and display name, when it says them. */
    String modId = "", modName = "";
    /** Ids of the mods it needs. */
    final Set<String> requires = new LinkedHashSet<>();
    private final Set<String> missing = new LinkedHashSet<>();
    /** Dependencies whose version is outside what the mod asks for: id -> {needed, found}. */
    final Map<String, String[]> ranges = new LinkedHashMap<>();
    /** What the converted classes link against, and what they were written for: a forced mod needs both for stand-ins. */
    Universe now, before;

    void range(String id, String needed, String found) {
        blockers.add("requires the mod '" + id + "' in a version of " + needed + ", but version " + found + " is there");
        ranges.put(id, new String[] {needed, found});
    }

    /**
     * The same facts for the loader's start-up window, one per line and tab separated, so that it needs no parser
     * library. See {@code dev.universalcraft.loader.Verdict}.
     */
    public String verdict() {
        StringBuilder sb = new StringBuilder();
        line(sb, "mod", modId, modName);
        line(sb, "problems", String.valueOf(blockers.size()));
        line(sb, "canLoad", String.valueOf(canLoadAnyway()));
        requires.forEach(r -> line(sb, "requires", r));
        missing.forEach(m -> line(sb, "missing", m));
        ranges.forEach((id, v) -> line(sb, "range", id, v[0], v[1]));
        broken.forEach((mixin, members) -> {
            String simple = mixin.substring(mixin.lastIndexOf('/') + 1);
            if (members.containsValue(ForcedMixins.Fix.MIXIN)) {
                line(sb, "leftout", simple);
                return;
            }
            members.forEach((member, fix) -> {
                int paren = member.indexOf('(');
                line(sb, fix == ForcedMixins.Fix.METHOD ? "leftout" : "optional", simple + "." + (paren < 0 ? member : member.substring(0, paren)));
            });
        });
        return sb.toString();
    }

    /** Never offer a forced launch when the JVM verifier or class-file parser will reject the converted bytecode. */
    boolean canLoadAnyway() {
        return !missingMod && blockers.stream().noneMatch(b -> b.startsWith("bytecode the game would refuse:"));
    }

    private static void line(StringBuilder sb, String... fields) {
        for (int i = 0; i < fields.length; i++) sb.append(i > 0 ? "\t" : "").append(fields[i] == null ? "" : fields[i].replaceAll("[\\t\\r\\n]+", " "));
        sb.append('\n');
    }

    public boolean ok() {
        return blockers.isEmpty();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(title).append('\n');
        sb.append(ok() ? "  RESULT: convertible\n" : "  RESULT: blocked (" + blockers.size() + " problems)\n");
        blockers.forEach(b -> sb.append("  [blocker] ").append(b).append('\n'));
        warnings.forEach(w -> sb.append("  [warning] ").append(w).append('\n'));
        return sb.toString();
    }
}
