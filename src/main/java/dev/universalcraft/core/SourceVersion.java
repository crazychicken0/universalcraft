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
