package dev.universalcraft.core;

import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Bytecode of the version a mod was built for, under the names the bridged mod uses, next to the target version's. */
final class MixinGames {
    private static final Map<Game, Map<String, String>> NAMED = new WeakHashMap<>();

    final Game from, to;
    private final Remapper bridge;
    private final Map<String, String> original = new HashMap<>();
    private final Map<String, ClassNode> nodes = new HashMap<>();
    /** Original methods by the "class.name(desc)" they were found to continue as. */
    final Map<String, MethodNode> successors = new HashMap<>();
    /** Handlers whose captured locals were rearranged, "class.name(desc)": they match the new method, not the old. */
    final java.util.Set<String> relocated = new java.util.HashSet<>();

    MixinGames(Game from, Game to, Remapper bridge) {
        this.from = from;
        this.to = to;
        this.bridge = bridge;
        for (String c : from.classes.keySet()) original.put(bridge.mapType(c), c);
    }

    boolean existed(String name) {
        return original.containsKey(name);
    }

    boolean exists(String name) {
        return to.classes.containsKey(name);
    }

    /** The class as the mod's authors saw it. */
    ClassNode before(String name) {
        return nodes.computeIfAbsent(name, n -> {
            if (!original.containsKey(n)) return null;
            ClassNode out = new ClassNode();
            from.node(original.get(n)).accept(new ClassRemapper(out, bridge));
            return out;
        });
    }

    ClassNode now(String name) {
        return exists(name) ? to.node(name) : null;
    }

    /** Mojang's name for an intermediary member; names that were never obfuscated are returned as they are. */
    String named(String member) {
        String n = named(to).get(member);
        if (n == null) n = named(from).get(member);
        return n == null ? member : n;
    }

    /** Intermediary member name to Mojang's simple name. Intermediary numbers are unique, so no owner is needed. */
    static Map<String, String> named(Game game) {
        synchronized (NAMED) {
            Map<String, String> known = NAMED.get(game);
            if (known != null) return known;
            Map<String, String> out = new HashMap<>();
            try {
                Names names = game.mojang().toIntermediary();
                for (var table : List.of(names.methods, names.fields)) {
                    table.values().forEach(m -> m.forEach((key, inter) -> {
                        if (!inter.matches("(method|field|comp)_\\d+")) return;
                        int end = key.indexOf('(') >= 0 ? key.indexOf('(') : key.indexOf(':');
                        out.putIfAbsent(inter, key.substring(0, end));
                    }));
                }
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            NAMED.put(game, out);
            return out;
        }
    }

    static MethodNode method(ClassNode c, String name, String desc) {
        return c == null ? null : c.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    /** The methods a selector picks in one class, in Mixin's order and number. */
    static List<MethodNode> select(ClassNode c, MixinSelector s) {
        List<MethodNode> out = new ArrayList<>();
        if (c == null) return out;
        int limit = s.max() < 0 ? 1 : s.max();
        for (MethodNode m : c.methods) {
            if (out.size() < limit && s.matches(c.name, m.name, m.desc)) out.add(m);
        }
        return out;
    }

    /** Whether two versions of a method are the same instruction for instruction. */
    static boolean same(MethodNode a, MethodNode b) {
        return a == b || a.desc.equals(b.desc) && ((a.access ^ b.access) & org.objectweb.asm.Opcodes.ACC_STATIC) == 0 && code(a).equals(code(b));
    }

    private static List<Object> code(MethodNode m) {
        Map<LabelNode, Integer> labels = new HashMap<>();
        List<Object> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof LabelNode l) labels.put(l, out.size());
            else if (i.getOpcode() >= 0) out.add(text(i));
        }
        int k = 0;
        for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() < 0) continue;
            if (i instanceof JumpInsnNode j) out.set(k, i.getOpcode() + ">" + labels.get(j.label));
            k++;
        }
        return out;
    }

    private static String text(AbstractInsnNode i) {
        String op = i.getOpcode() + " ";
        if (i instanceof MethodInsnNode m) return op + m.owner + "." + m.name + m.desc;
        if (i instanceof FieldInsnNode f) return op + f.owner + "." + f.name + ":" + f.desc;
        if (i instanceof TypeInsnNode t) return op + t.desc;
        if (i instanceof LdcInsnNode l) return op + l.cst;
        if (i instanceof IntInsnNode n) return op + n.operand;
        if (i instanceof VarInsnNode v) return op + v.var;
        if (i instanceof IincInsnNode n) return op + n.var + "+" + n.incr;
        if (i instanceof InvokeDynamicInsnNode d) return op + d.name + d.desc + Arrays.toString(d.bsmArgs);
        return op;
    }

    /**
     * How alike two method bodies are, 0 to 1, by the members, types and constants they use. Descriptors are ignored,
     * so a changed parameter elsewhere does not count against a match.
     */
    double likeness(MethodNode a, MethodNode b) {
        Map<String, Integer> x = features(a), y = features(b);
        int common = 0, total = 0;
        for (var e : x.entrySet()) {
            common += Math.min(e.getValue(), y.getOrDefault(e.getKey(), 0));
            total += e.getValue();
        }
        for (int n : y.values()) total += n;
        return total == 0 ? 0 : 2.0 * common / total;
    }

    /** How many distinct things a method body mentions: with few, likeness means little. */
    int evidence(MethodNode m) {
        return features(m).size();
    }

    private Map<String, Integer> features(MethodNode m) {
        Map<String, Integer> out = new HashMap<>();
        for (AbstractInsnNode i : m.instructions) {
            String s = null;
            if (i instanceof MethodInsnNode c) s = c.owner + "." + named(c.name);
            else if (i instanceof FieldInsnNode f) s = f.owner + ":" + named(f.name);
            else if (i instanceof TypeInsnNode t) s = t.desc;
            else if (i instanceof LdcInsnNode l) s = "=" + l.cst;
            else if (i instanceof InvokeDynamicInsnNode d) s = "indy " + d.name;
            if (s != null) out.merge(s, 1, Integer::sum);
        }
        return out;
    }

    /** Members of {@code c} that the other version does not have, by name and descriptor. */
    static Set<String> keys(ClassNode c) {
        Set<String> out = new HashSet<>();
        if (c != null) c.methods.forEach(m -> out.add(m.name + m.desc));
        return out;
    }
}
