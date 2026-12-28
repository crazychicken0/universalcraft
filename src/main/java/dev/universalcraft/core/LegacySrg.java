package dev.universalcraft.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Names for Forge mods of 1.12.2 and older: MCP's class names with SRG member ids ({@code func_1_a}, {@code field_2_b}).
 * No mapping leads from those versions to later ones directly: they are older than Mojang's mappings and Fabric's
 * intermediary. But Forge's MCPConfig kept an SRG id from version to version for as long as the member stayed the same,
 * so an id is followed through later versions (1.14.4 to 1.16.5, which have intermediary names) to the intermediary
 * name. A member whose id does not arrive has no counterpart by name and needs a translation by meaning.
 */
final class LegacySrg {
    static final Pattern MEMBER = Pattern.compile("(?:func|field)_\\d+_\\w+");

    /** One later version: MCPConfig's official-to-SRG file (the old tsrg form) and official-to-intermediary. */
    record Hop(List<String> tsrg, Names intermediary) { }

    /** A class file's view of the old names: named classes, and members keyed by named owner. */
    record Old(Set<String> classes, Names members) { }

    /** Parses an old {@code joined.srg}. The result's members map each SRG member to itself, under its named class. */
    static Old srg(List<String> lines) {
        Set<String> classes = new HashSet<>();
        Names members = new Names();
        for (String line : lines) {
            String[] p = line.strip().split(" ");
            if (p[0].equals("CL:")) classes.add(p[2]);
            else if (p[0].equals("FD:")) {
                int i = p[2].lastIndexOf('/');
                members.field(p[2].substring(0, i), p[2].substring(i + 1), p[2].substring(i + 1));
            } else if (p[0].equals("MD:")) {
                int i = p[3].lastIndexOf('/');
                members.method(p[3].substring(0, i), p[3].substring(i + 1) + p[4], p[3].substring(i + 1));
            }
        }
        return new Old(classes, members);
    }

    /**
     * The old names to intermediary, for every class and member that arrives. Later hops win where two disagree. Methods
     * are keyed by name and old descriptor, fields by name alone (the old files give fields no descriptor).
     *
     * @param now the intermediary names (classes, methods, fields) that the newest supported version still has
     */
    static Names chain(Old old, List<Hop> hops, Set<String> now) {
        Map<String, String> byId = new HashMap<>();
        Map<String, String> byClass = new HashMap<>();
        Map<String, String> home = new HashMap<>(); // intermediary member -> intermediary class that declares it
        for (Hop hop : hops) {
            String owner = null;
            for (String line : hop.tsrg) {
                if (line.isBlank() || line.startsWith("tsrg2")) continue;
                String[] p = line.strip().split(" ");
                if (!line.startsWith("\t")) {
                    owner = p[0];
                    String to = hop.intermediary.classes.get(owner);
                    if (to != null && now.contains(to)) byClass.put(p[1], to);
                    continue;
                }
                boolean method = p.length > 2 && p[1].startsWith("(");
                String srg = p[method ? 2 : 1];
                if (!MEMBER.matcher(srg).matches()) continue;
                String to = method ? hop.intermediary.methods.getOrDefault(owner, Map.of()).get(p[0] + p[1])
                        : field(hop.intermediary.fields.getOrDefault(owner, Map.of()), p[0]);
                if (to == null || !now.contains(to)) continue;
                byId.put(srg, to);
                home.put(to, hop.intermediary.classes.get(owner));
            }
        }
        Names out = new Names();
        Set<String> classes = new HashSet<>(old.classes);
        classes.addAll(old.members.methods.keySet());
        classes.addAll(old.members.fields.keySet());
        for (String c : classes) {
            Map<String, Integer> votes = new HashMap<>();
            old.members.methods.getOrDefault(c, Map.of()).forEach((key, srg) -> {
                String to = byId.get(srg);
                if (to == null) return;
                out.method(c, key, to);
                votes.merge(home.get(to), 1, Integer::sum);
            });
            old.members.fields.getOrDefault(c, Map.of()).forEach((key, srg) -> {
                String to = byId.get(srg);
                if (to == null) return;
                out.field(c, key, to);
                votes.merge(home.get(to), 1, Integer::sum);
            });
            String to = byClass.get(c);
            // Renamed classes: where most of their members went, but two at least, since one member can move alone.
            if (to == null) to = votes.entrySet().stream().filter(e -> e.getValue() >= 2)
                    .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                    .map(Map.Entry::getKey).orElse(null);
            if (to != null) out.classes.put(c, to);
        }
        return out;
    }

    private static String field(Map<String, String> byNameAndDesc, String name) {
        for (var e : byNameAndDesc.entrySet()) if (e.getKey().startsWith(name + ":")) return e.getValue();
        return null;
    }
}
