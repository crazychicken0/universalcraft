package dev.universalcraft.core;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Finds classes that Mojang renamed or moved between two versions, by comparing what is inside them. Each class
 * becomes a set of features (members, strings, calls, supertypes, words of its name), rare features count for more,
 * and a pair is accepted only when each side is clearly the other's best match.
 */
final class Renames {
    /** Bump when results change, so cached results are recomputed. */
    static final String REVISION = "4";
    private static final double MIN_SCORE = 0.45, MIN_LEAD = 1.25;
    /** Nested classes with everyday names (Visitor, Handler) resemble each other across unrelated outer classes. */
    private static final double MIN_REHOMED = 0.6;
    /** A class that only moved, or whose outer class did, and which kept its own name, needs less proof. */
    private static final double MIN_SAME_NAME = 0.05, MIN_HEIR = 0.75;

    record Match(String to, double score, double lead) { }

    /**
     * Class renames from {@code a} to {@code b}, also looking through a version in between: the smaller the step, the
     * more a class still resembles itself. Names on which the two routes disagree are left out.
     *
     * @param between may be null
     */
    static Map<String, String> classes(Game a, Game between, Game b) throws IOException {
        Map<String, String> direct = targets(classes(a, b));
        if (between == null) return direct;
        Map<String, String> first = targets(classes(a, between)), second = targets(classes(between, b));
        Map<String, String> out = new TreeMap<>(direct);
        Set<String> all = new HashSet<>(first.keySet());
        all.addAll(second.keySet());
        for (String old : all) {
            if (!a.mojang().classes().containsKey(old) || b.mojang().classes().containsKey(old)) continue;
            String via = first.getOrDefault(old, old);
            via = second.getOrDefault(via, via);
            if (!b.mojang().classes().containsKey(via)) continue;
            String previous = out.putIfAbsent(old, via);
            if (previous != null && !previous.equals(via)) out.remove(old);
        }
        Map<String, Integer> uses = new HashMap<>();
        out.values().forEach(v -> uses.merge(v, 1, Integer::sum));
        out.values().removeIf(v -> uses.get(v) > 1);
        return out;
    }

    /** @param members "owner.key" to the new "owner.key", for members whose own name changed */
    record Found(Map<String, String> classes, Map<String, String> members) { }

    /** All renames from {@code a} to {@code b}, remembered next to the downloaded games. */
    static Found load(Game a, Game b, Bridge.Games games) throws IOException {
        java.nio.file.Path file = a.cached("renames-" + a.version + "-" + b.version + "-r" + REVISION + ".txt");
        if (!java.nio.file.Files.exists(file)) {
            boolean across = !a.named && !b.version.equals(Bridge.FIRST_NAMED);
            Found f = find(a, across ? games.get(Bridge.FIRST_NAMED) : null, b);
            StringBuilder text = new StringBuilder();
            f.classes.forEach((x, y) -> text.append("c\t").append(x).append('\t').append(y).append('\n'));
            f.members.forEach((x, y) -> text.append("m\t").append(x).append('\t').append(y).append('\n'));
            Game.save(file, text.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8), null);
        }
        Found out = new Found(new HashMap<>(), new HashMap<>());
        for (String line : java.nio.file.Files.readAllLines(file)) {
            String[] p = line.split("\t");
            (p[0].equals("c") ? out.classes : out.members).put(p[1], p[2]);
        }
        return out;
    }

    private static Found find(Game a, Game between, Game b) throws IOException {
        Map<String, String> classes = classes(a, between, b);
        Map<String, String> members = new TreeMap<>(MemberRenames.find(a, b, classes));
        if (between == null) return new Found(classes, members);
        Map<String, String> first = targets(classes(a, between)), second = targets(classes(between, b));
        Map<String, String> one = MemberRenames.find(a, between, first), two = MemberRenames.find(between, b, second);
        for (ClassInfo c : a.mojang().classes().values()) {
            for (var keys : List.of(c.methods.keySet(), c.fields.keySet())) {
                for (String key : keys) {
                    String old = c.name + "." + key;
                    String mid = one.getOrDefault(old, MemberRenames.moved(old, first));
                    String end = two.getOrDefault(mid, MemberRenames.moved(mid, second));
                    if (MemberRenames.name(old).equals(MemberRenames.name(end)) || !exists(b, end)
                            || !classes.getOrDefault(c.name, c.name).equals(end.substring(0, end.indexOf('.')))) continue;
                    String previous = members.putIfAbsent(old, end);
                    if (previous != null && !previous.equals(end)) members.remove(old);
                }
            }
        }
        return new Found(classes, members);
    }

    private static boolean exists(Game g, String member) throws IOException {
        int dot = member.indexOf('.');
        ClassInfo c = g.mojang().classes().get(member.substring(0, dot));
        String key = member.substring(dot + 1);
        return c != null && (c.methods.containsKey(key) || c.fields.containsKey(key));
    }

    private static Map<String, String> targets(Map<String, Match> found) {
        Map<String, String> out = new TreeMap<>();
        found.forEach((old, m) -> out.put(old, m.to));
        return out;
    }

    /** Old class name to new, for classes present in {@code a} only and {@code b} only. */
    static Map<String, Match> classes(Game a, Game b) throws IOException {
        return classes(nodes(a, b), nodes(b, a));
    }

    private static Map<String, Set<String>> nodes(Game g, Game other) throws IOException {
        Set<String> theirs = other.mojang().classes().keySet();
        Map<String, Set<String>> out = new HashMap<>();
        g.namedNodes(n -> {
            // Numbers of anonymous classes shift with every edit, so they say nothing about identity.
            if (!theirs.contains(n.name) && !Character.isDigit(simple(n.name).charAt(0)) && !n.name.endsWith("package-info")) out.put(n.name, features(n));
        });
        return out;
    }

    /** @param olds raw features of classes that vanished, @param news of classes that appeared */
    static Map<String, Match> classes(Map<String, Set<String>> olds, Map<String, Set<String>> news) {
        Map<String, Match> found = new TreeMap<>();
        for (int round = 0; round < 6; round++) {
            int before = found.size();
            Map<String, Set<String>> x = resolved(olds, targets(found)), y = resolved(news, Map.of());
            Map<String, Double> weight = weights(List.of(x.values(), y.values()));
            Map<String, List<String>> index = new HashMap<>();
            y.forEach((name, fs) -> fs.forEach(f -> index.computeIfAbsent(f, k -> new ArrayList<>()).add(name)));
            Map<String, Double> size = new HashMap<>();
            for (var m : List.of(x, y)) m.forEach((name, fs) -> size.put(name, fs.stream().mapToDouble(weight::get).sum()));

            Map<String, Map<String, Double>> forward = new HashMap<>(), backward = new HashMap<>();
            x.forEach((name, fs) -> {
                Map<String, Double> shared = new HashMap<>();
                for (String f : fs) {
                    for (String c : index.getOrDefault(f, List.of())) shared.merge(c, weight.get(f), Double::sum);
                }
                shared.forEach((c, w) -> {
                    double score = w / (size.get(name) + size.get(c) - w);
                    if (score < MIN_SAME_NAME / 2) return;
                    forward.computeIfAbsent(name, k -> new HashMap<>()).put(c, score);
                    backward.computeIfAbsent(c, k -> new HashMap<>()).put(name, score);
                });
            });
            Map<String, Match> next = new TreeMap<>();
            Map<String, List<String>> namesakes = bySimpleName(y.keySet()), oldNamesakes = bySimpleName(x.keySet());
            forward.forEach((name, scores) -> {
                String best = scores.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
                double score = scores.get(best);
                double rival = Math.max(second(scores, best), second(backward.get(best), name));
                double lead = rival == 0 ? 99 : score / rival;
                List<String> same = namesakes.getOrDefault(simple(name), List.of());
                boolean only = same.size() == 1 && oldNamesakes.get(simple(name)).size() == 1 && !name.contains("$") && !same.get(0).contains("$");
                if (!same.isEmpty() && !same.contains(best)) {
                    // Something else resembles it more. Either the class was split, or its name was given to another one.
                    double heir = scores.getOrDefault(same.get(0), 0.0);
                    if (only && heir >= score * MIN_HEIR) next.put(name, new Match(same.get(0), heir, heir / score));
                    return;
                }
                double need = name.contains("$") || best.contains("$") ? MIN_REHOMED : MIN_SCORE;
                if (score >= need && lead >= MIN_LEAD || only && score >= MIN_SAME_NAME && lead >= 1) next.put(name, new Match(best, score, lead));
            });
            // The nested classes of a matched class are matched by name first.
            for (String name : x.keySet()) {
                int cut = name.lastIndexOf('$');
                if (cut < 0) continue;
                Match outer = found.get(name.substring(0, cut));
                if (outer == null) continue;
                String same = outer.to + name.substring(cut);
                Double score = forward.getOrDefault(name, Map.of()).get(same);
                if (score != null && score >= MIN_SAME_NAME) next.put(name, new Match(same, score, 99));
            }
            // Same name or not, a class none of whose members survived is a different design.
            next.entrySet().removeIf(e -> keptNothing(x.get(e.getKey()), y.get(e.getValue().to)));
            Map<String, Integer> uses = new HashMap<>();
            next.values().forEach(m -> uses.merge(m.to, 1, Integer::sum));
            next.values().removeIf(m -> uses.get(m.to) > 1);
            found = next;
            if (found.size() == before) break;
        }
        return found;
    }

    private static boolean keptNothing(Set<String> old, Set<String> now) {
        List<String> names = old.stream().filter(f -> f.matches("(field|method) [^ (<]+")).toList();
        return names.size() >= 5 && names.stream().noneMatch(now::contains);
    }

    private static String simple(String name) {
        return name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('$')) + 1);
    }

    private static Map<String, List<String>> bySimpleName(Collection<String> names) {
        Map<String, List<String>> out = new HashMap<>();
        for (String n : names) out.computeIfAbsent(simple(n), k -> new ArrayList<>()).add(n);
        return out;
    }

    static double second(Map<String, Double> scores, String best) {
        return scores.entrySet().stream().filter(e -> !e.getKey().equals(best)).mapToDouble(Map.Entry::getValue).max().orElse(0);
    }

    static Map<String, Double> weights(List<Collection<Set<String>>> sides) {
        Map<String, Integer> count = new HashMap<>();
        int total = 0;
        for (Collection<Set<String>> side : sides) {
            for (Set<String> fs : side) {
                total++;
                for (String f : fs) count.merge(f, 1, Integer::sum);
            }
        }
        double all = total;
        Map<String, Double> out = new HashMap<>();
        // A feature seen once in the whole pool is evidence against a match, but not proof: do not let it dominate.
        count.forEach((f, n) -> out.put(f, Math.log(1 + all / Math.max(n, 2)) * (f.startsWith("name ") ? 1.5 : 1)));
        return out;
    }

    /** Replaces game class names in features: known renames by the new name, others by their simple name. */
    private static Map<String, Set<String>> resolved(Map<String, Set<String>> in, Map<String, String> known) {
        Map<String, Set<String>> out = new HashMap<>();
        in.forEach((name, fs) -> {
            Set<String> r = new HashSet<>();
            for (String f : fs) r.add(resolve(f, known));
            out.put(name, r);
        });
        return out;
    }

    /** Class names inside features are wrapped in angle brackets. */
    static String resolve(String f, Map<String, String> known) {
        if (f.indexOf('<') < 0) return f;
        StringBuilder out = new StringBuilder();
        for (int at = 0; ; ) {
            int open = f.indexOf('<', at), close = f.indexOf('>', open);
            if (open < 0 || close < 0) return out.append(f, at, f.length()).toString();
            String c = f.substring(open + 1, close);
            c = known.getOrDefault(c, c);
            out.append(f, at, open).append('<').append(c.substring(c.lastIndexOf('/') + 1)).append('>');
            at = close + 1;
        }
    }

    static Set<String> features(ClassNode n) {
        Set<String> out = new HashSet<>();
        String simple = n.name.substring(n.name.lastIndexOf('/') + 1);
        for (String w : simple.split("(?=[A-Z$])")) out.add("name " + w);
        out.add("name " + simple.substring(simple.lastIndexOf('$') + 1) + ".");
        out.add("package " + n.name.substring(0, n.name.lastIndexOf('/') + 1));
        if (n.superName != null) out.add("super <" + n.superName + ">");
        for (String i : n.interfaces) out.add("super <" + i + ">");
        for (FieldNode f : n.fields) {
            if (f.name.contains("$")) continue;
            out.add("field " + f.name);
            out.add("field " + f.name + " " + type(Type.getType(f.desc)));
        }
        for (MethodNode m : n.methods) {
            if (!m.name.contains("$")) {
                if (!m.name.startsWith("<")) out.add("method " + m.name);
                out.add("method " + m.name + desc(m.desc));
            }
            code(m, out);
        }
        return out;
    }

    static void code(MethodNode m, Set<String> out) {
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof LdcInsnNode l && !(l.cst instanceof Type)) out.add("const " + l.cst.toString().replace('<', '(').replace('>', ')'));
            else if (insn instanceof MethodInsnNode c && !c.owner.startsWith("java/")) out.add("call <" + c.owner + ">." + c.name.replace("<init>", "new"));
            else if (insn instanceof FieldInsnNode c && !c.name.contains("$")) out.add("use <" + c.owner + ">." + c.name);
        }
    }

    private static String desc(String desc) {
        StringBuilder s = new StringBuilder("(");
        for (Type t : Type.getArgumentTypes(desc)) s.append(type(t));
        return s.append(')').append(type(Type.getReturnType(desc))).toString();
    }

    private static String type(Type t) {
        if (t.getSort() == Type.ARRAY) return "[".repeat(t.getDimensions()) + type(t.getElementType());
        return t.getSort() == Type.OBJECT ? "<" + t.getInternalName() + ">" : t.getDescriptor();
    }
}
