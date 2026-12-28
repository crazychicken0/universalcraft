package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decides which Minecraft version a mod was really compiled against. Metadata often states a range whose lower bound
 * the mod was never built on, and comparing with the wrong version makes every later check wrong.
 */
final class SourceVersion {
    private static final Pattern MC = Pattern.compile("(?<![\\d.])(?:1\\.(?:\\d|1\\d|2[01])(?!\\d)|2[6-9]\\.\\d+)(?:\\.\\d+)?");

    private SourceVersion() { }

    /** Every version mentioned, in order of first mention. */
    static Set<String> mentioned(String... texts) {
        Set<String> out = new LinkedHashSet<>();
        for (String t : texts) {
            if (t == null) continue;
            for (Matcher m = MC.matcher(t); m.find(); ) out.add(m.group());
        }
        // Fabric's mappings start at 1.14; anything older here is the mod's own version number.
        out.removeIf(v -> Converter.compare(v, "1.14") < 0);
        return out;
    }

    /** Forge's major version of each release it read with these names, for mods that do not name the game's version. */
    private static final String[][] FORGE = {{"37", "1.17.1"}, {"38", "1.18"}, {"39", "1.18.1"}, {"40", "1.18.2"}, {"41", "1.19"},
            {"42", "1.19.1"}, {"43", "1.19.2"}, {"44", "1.19.3"}, {"45", "1.19.4"}, {"46", "1.20"}, {"47", "1.20.1"},
            {"48", "1.20.2"}, {"49", "1.20.4"}};
    /** The releases most mods are built on: what is compared when the pack format says nothing. */
    private static final Set<String> COMMON = Set.of("1.17.1", "1.18.2", "1.19.2", "1.19.4", "1.20.1", "1.20.4");
    private static final Map<String, String> PACK_FORMAT = Map.of("7", "1.17.1", "8", "1.18.2", "9", "1.19.2",
            "10", "1.19.2", "12", "1.19.4", "13", "1.19.4", "15", "1.20.1", "18", "1.20.2", "22", "1.20.4", "26", "1.20.4");

    /**
     * Candidates for a Forge mod that states no Minecraft version: its Forge and loader version ranges give the oldest
     * release it runs on, and pack.mcmeta usually names the one it was built on.
     */
    static Set<String> guessForge(String forgeRange, String loaderRange, byte[] packMeta) {
        int oldest = Math.max(lowest(forgeRange), lowest(loaderRange));
        Set<String> out = new LinkedHashSet<>();
        if (oldest < 0) return out;
        Matcher format = Pattern.compile("\"pack_format\"\\s*:\\s*(\\d+)")
                .matcher(packMeta == null ? "" : new String(packMeta, java.nio.charset.StandardCharsets.UTF_8));
        String packed = format.find() ? PACK_FORMAT.get(format.group(1)) : null;
        for (String[] f : FORGE) if (f[1].equals(packed) && Integer.parseInt(f[0]) >= oldest) out.add(packed);
        if (out.isEmpty()) {
            for (String[] f : FORGE) if (Integer.parseInt(f[0]) >= oldest && COMMON.contains(f[1])) out.add(f[1]);
        }
        return out;
    }

    /** The major number a Maven range starts at, or -1. */
    private static int lowest(String range) {
        if (range == null) return -1;
        Matcher m = Pattern.compile("^\\s*[\\[(]?\\s*(\\d{1,3})(?!\\d)").matcher(range);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    interface Index {
        /** The game's classes under the names the mod uses, or null if this version cannot be loaded. */
        Map<String, ClassInfo> classes(String version);
    }

    /** The candidate in which the fewest of the mod's references to the game are missing; later versions win ties. */
    static String best(Collection<String> candidates, Collection<byte[]> mod, Index index) {
        if (candidates.isEmpty()) return null;
        if (candidates.size() == 1) return candidates.iterator().next();
        Set<List<String>> uses = new HashSet<>();
        for (byte[] b : mod) collect(b, uses);
        String best = null;
        long fewest = Long.MAX_VALUE;
        for (String v : candidates) {
            Map<String, ClassInfo> classes = index.classes(v);
            if (classes == null) continue;
            Universe game = new Universe(List.of(classes));
            long missing = uses.stream().filter(u -> {
                if (!u.get(0).startsWith("net/minecraft/")) return false;
                if (game.get(u.get(0)) == null) return true;
                return u.size() > 1 && (u.get(1).contains("(") ? game.method(u.get(0), u.get(1)) : game.field(u.get(0), u.get(1))).member() == null;
            }).count();
            if (missing < fewest || missing == fewest && Converter.compare(v, best) > 0) {
                best = v;
                fewest = missing;
            }
        }
        return best == null ? candidates.iterator().next() : best;
    }

    private static void collect(byte[] bytes, Set<List<String>> uses) {
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        if (c.superName != null) uses.add(List.of(c.superName));
        c.interfaces.forEach(i -> uses.add(List.of(i)));
        Mixins.targets(c).forEach(t -> uses.add(List.of(t)));
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode x) uses.add(List.of(x.owner, x.name + x.desc));
                else if (i instanceof FieldInsnNode x) uses.add(List.of(x.owner, x.name + ":" + x.desc));
            }
        }
    }
}
