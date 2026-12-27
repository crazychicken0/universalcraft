package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Finds methods and fields that Mojang renamed inside a class that still exists (itself perhaps renamed). Both must
 * have the same type, and must do the same things and be used from the same places. Members are written "owner.key".
 */
final class MemberRenames {
    private static final double MIN_SCORE = 0.5, MIN_LEAD = 1.5;

    static Map<String, String> find(Game a, Game b, Map<String, String> classes) throws IOException {
        Map<String, Map<String, Set<String>>> olds = new HashMap<>(), news = new HashMap<>();
        Map<String, String> back = new HashMap<>();
        classes.forEach((x, y) -> back.put(y, x));
        for (ClassInfo c : a.mojang().classes().values()) {
            ClassInfo d = b.mojang().classes().get(classes.getOrDefault(c.name, c.name));
            if (d == null) continue;
            pool(c, d, k -> resolve(k, classes), k -> k, b, olds);
            pool(d, c, k -> k, k -> resolve(k, classes), a, news);
        }
        describe(a, olds, classes);
        describe(b, news, Map.of());
        Map<String, Double> weight = Renames.weights(List.of(
                olds.values().stream().flatMap(m -> m.values().stream()).toList(),
                news.values().stream().flatMap(m -> m.values().stream()).toList()));

        Map<String, String> out = new TreeMap<>();
        olds.forEach((owner, mine) -> {
            String nowOwner = classes.getOrDefault(owner, owner);
            Map<String, Set<String>> theirs = news.getOrDefault(nowOwner, Map.of());
            Map<String, Map<String, Double>> forward = new HashMap<>(), backward = new HashMap<>();
            mine.forEach((k, fs) -> theirs.forEach((k2, fs2) -> {
                if (!type(resolve(k, classes)).equals(type(resolve(k2, Map.of())))) return;
                double shared = 0, all = 0;
                for (String f : fs) {
                    all += weight.get(f);
                    if (fs2.contains(f)) shared += weight.get(f);
                }
                for (String f : fs2) if (!fs.contains(f)) all += weight.get(f);
                double score = all == 0 ? 0 : shared / all;
                forward.computeIfAbsent(k, x -> new HashMap<>()).put(k2, score);
                backward.computeIfAbsent(k2, x -> new HashMap<>()).put(k, score);
            }));
            forward.forEach((k, scores) -> {
                String best = scores.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
                double score = scores.get(best);
                double rival = Math.max(Renames.second(scores, best), Renames.second(backward.get(best), k));
                if (score >= MIN_SCORE && score >= rival * MIN_LEAD) out.put(owner + "." + k, nowOwner + "." + best);
            });
        });
        return out;
    }

    /** A member as "owner.key", with its classes renamed but not itself. */
    static String moved(String member, Map<String, String> classes) {
        int dot = member.indexOf('.');
        String owner = member.substring(0, dot);
        return classes.getOrDefault(owner, owner) + "." + resolve(member.substring(dot + 1), classes);
    }

    static String name(String member) {
        return member.substring(member.indexOf('.') + 1).split("[(:]", 2)[0];
    }

    private static String type(String key) {
        int i = key.indexOf('(');
        return key.substring(i < 0 ? key.indexOf(':') : i);
    }

    private static String resolve(String key, Map<String, String> classes) {
        int i = key.indexOf('(') < 0 ? key.indexOf(':') : key.indexOf('(');
        StringBuilder s = new StringBuilder(key.substring(0, i));
        for (int at = i; at < key.length(); at++) {
            char ch = key.charAt(at);
            s.append(ch);
            if (ch != 'L') continue;
            int end = key.indexOf(';', at);
            String c = key.substring(at + 1, end);
            s.append(classes.getOrDefault(c, c)).append(';');
            at = end;
        }
        return s.toString();
    }

    /** Members of {@code c} that have no counterpart in {@code d} or anything above it. */
    private static void pool(ClassInfo c, ClassInfo d, java.util.function.UnaryOperator<String> mine,
                             java.util.function.UnaryOperator<String> theirs, Game other, Map<String, Map<String, Set<String>>> out) throws IOException {
        Map<String, ClassInfo> others = other.mojang().classes();
        for (boolean method : new boolean[] {true, false}) {
            Set<String> have = new HashSet<>();
            for (String up : Names.ancestors(d.name, others::get)) {
                ClassInfo u = others.get(up);
                if (u != null) (method ? u.methods : u.fields).keySet().forEach(k -> have.add(theirs.apply(k)));
            }
            for (String k : (method ? c.methods : c.fields).keySet()) {
                if (k.startsWith("<") || k.substring(0, k.length() - type(k).length()).contains("$")) continue;
                if (!have.contains(mine.apply(k))) out.computeIfAbsent(c.name, x -> new HashMap<>()).put(k, new HashSet<>());
            }
        }
    }

    private static void describe(Game g, Map<String, Map<String, Set<String>>> pool, Map<String, String> classes) throws IOException {
        Map<String, ClassInfo> infos = g.mojang().classes();
        pool.forEach((owner, members) -> members.forEach((key, fs) -> {
            for (String w : key.substring(0, key.length() - type(key).length()).split("(?=[A-Z])|_")) fs.add("word " + w.toLowerCase(java.util.Locale.ROOT));
            ClassInfo c = infos.get(owner);
            Integer acc = (key.indexOf('(') < 0 ? c.fields : c.methods).get(key);
            fs.add("access " + (acc & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)));
        }));
        g.namedNodes(n -> {
            for (MethodNode m : n.methods) body(n, m, infos, pool, classes);
        });
    }

    private static void body(ClassNode n, MethodNode m, Map<String, ClassInfo> infos, Map<String, Map<String, Set<String>>> pool, Map<String, String> classes) {
        Set<String> own = pool.getOrDefault(n.name, Map.of()).get(m.name + m.desc);
        if (own != null) {
            Set<String> code = new HashSet<>();
            Renames.code(m, code);
            for (String f : code) own.add(Renames.resolve(f, classes));
        }
        String where = Renames.resolve("in <" + n.name + ">.", classes) + m.name.replaceAll("\\d+", "");
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof MethodInsnNode c) used(c.owner, c.name + c.desc, true, where, infos, pool);
            else if (insn instanceof FieldInsnNode f) {
                used(f.owner, f.name + ":" + f.desc, false, where + (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC ? " put" : ""), infos, pool);
            } else if (insn instanceof InvokeDynamicInsnNode i) {
                for (Object arg : i.bsmArgs) {
                    if (arg instanceof org.objectweb.asm.Handle h && h.getTag() >= Opcodes.H_INVOKEVIRTUAL) used(h.getOwner(), h.getName() + h.getDesc(), true, where, infos, pool);
                }
            }
        }
    }

    private static void used(String owner, String key, boolean method, String where, Map<String, ClassInfo> infos, Map<String, Map<String, Set<String>>> pool) {
        if (owner.startsWith("[") || !infos.containsKey(owner)) return;
        for (String a : Names.ancestors(owner, infos::get)) {
            ClassInfo c = infos.get(a);
            if (c == null || !(method ? c.methods : c.fields).containsKey(key)) continue;
            Set<String> fs = pool.getOrDefault(a, Map.of()).get(key);
            if (fs != null) fs.add(where);
            return;
        }
    }
}
