package dev.universalcraft.core;

import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Gives NeoForge mixins intermediary names. NeoForge runs on Mojang's names, so its mods write them directly into
 * mixin annotations and ship no refmap. {@link #remapper()} maps members through a mixin's targets;
 * {@link #prepare} rewrites the annotation strings, which an ordinary class remapper leaves alone.
 */
final class MixinNames {
    private final Game game;
    private final Remapper names;
    private final Remapper mapper;
    private final Report report;
    private final Map<String, ClassNode> mixins = new HashMap<>();
    private final Map<String, ClassInfo> merged;
    private final Function<String, ClassInfo> lookup;

    /**
     * @param classes class files of the mod, under Mojang names
     * @param lookup  finds any class under Mojang names
     */
    MixinNames(Game game, Collection<byte[]> classes, Function<String, ClassInfo> lookup, Report report) throws IOException {
        this.game = game;
        this.report = report;
        Map<String, ClassInfo> own = new HashMap<>();
        for (byte[] b : classes) {
            ClassNode n = new ClassNode();
            new ClassReader(b).accept(n, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            if (Mixins.mixin(n) == null) continue;
            mixins.put(n.name, n);
            own.put(n.name, ClassInfo.read(b));
        }
        merged = Mixins.merged(mixins.values(), own);
        this.lookup = n -> merged.containsKey(n) ? merged.get(n) : lookup.apply(n);
        names = game.mojang().toIntermediary().remapper(this.lookup);
        mapper = new Remapper() {
            @Override
            public String map(String name) {
                return names.map(name);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                for (String p : prefixes(owner)) {
                    if (!name.startsWith(p) || name.length() == p.length()) continue;
                    return p + names.mapMethodName(owner, name.substring(p.length()), desc);
                }
                return names.mapMethodName(owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return names.mapFieldName(owner, name, desc);
            }

            @Override
            public String mapInvokeDynamicMethodName(String name, String desc) {
                return names.mapInvokeDynamicMethodName(name, desc);
            }
        };
    }

    /** Use this instead of the plain remapper for all of the mod's classes, not only its mixins. */
    Remapper remapper() {
        return mapper;
    }

    private final Map<String, Set<String>> prefixes = new HashMap<>();

    /** "shadow$" and the like: Mixin strips these before it looks for the target, so they must survive renaming. */
    private Set<String> prefixes(String owner) {
        ClassNode c = mixins.get(owner);
        if (c == null) return Set.of();
        return prefixes.computeIfAbsent(owner, k -> {
            Set<String> out = new TreeSet<>();
            out.add("shadow$");
            for (MethodNode m : c.methods) {
                for (AnnotationNode a : Verifier.annotations(m)) {
                    if (a.desc.equals(Mixins.MIXIN + "Shadow;") && Verifier.value(a, "prefix") instanceof String s) out.add(s);
                }
            }
            for (AnnotationNode i : Mixins.interfaces(c)) if (Verifier.value(i, "prefix") instanceof String s) out.add(s);
            out.remove("");
            return out;
        });
    }

    /** Rewrites the annotation strings of a mixin; everything else is left for {@link #remapper()}. */
    byte[] prepare(byte[] bytes) {
        ClassNode known = mixins.get(new ClassReader(bytes).getClassName());
        return known == null ? bytes : Mixins.edit(bytes, this::prepare);
    }

    private boolean prepare(ClassNode node) {
        AnnotationNode mixin = Mixins.mixin(node);
        List<String> targets = Mixins.targets(node);
        List<Object> strings = new ArrayList<>();
        for (Object t : Verifier.list(Verifier.value(mixin, "targets"))) strings.add(names.mapType(Mixins.internal((String) t)));
        if (!strings.isEmpty()) Mixins.set(mixin, "targets", strings);
        node.fields.forEach(f -> Verifier.annotations(f).forEach(a -> aliases(a, targets, f.desc, true)));
        for (MethodNode m : node.methods) method(node, m, targets);
        return true;
    }

    private void aliases(AnnotationNode a, List<String> targets, String desc, boolean field) {
        if (!a.desc.equals(Mixins.MIXIN + "Shadow;") && !a.desc.equals(Mixins.MIXIN + "Overwrite;")) return;
        List<Object> out = new ArrayList<>();
        for (Object s : Verifier.list(Verifier.value(a, "aliases"))) out.add(member(targets, (String) s, desc, field));
        if (!out.isEmpty()) Mixins.set(a, "aliases", out);
    }

    /** Looks a member with a known descriptor up in each target; the original name if none has it. */
    private String member(List<String> targets, String name, String desc, boolean field) {
        for (String t : targets) {
            String n = field ? names.mapFieldName(t, name, desc) : names.mapMethodName(t, name, desc);
            if (!n.equals(name)) return n;
        }
        return name;
    }

    private void method(ClassNode node, MethodNode m, List<String> targets) {
        String where = "mixin " + node.name + "." + m.name;
        List<MethodNode> hooked = new ArrayList<>();
        for (AnnotationNode a : Verifier.annotations(m)) {
            aliases(a, targets, m.desc, false);
            if (Mixins.accessor(a)) {
                String name = Mixins.accessed(m, a, targets);
                if (name == null) continue;
                // Always spelled out: the method's own name no longer hints at an intermediary one.
                Mixins.set(a, "value", member(targets, name, Mixins.accessedDesc(m, a, name), a.desc.endsWith("/Accessor;")));
            } else if (Mixins.injector(a)) {
                List<Object> selectors = new ArrayList<>();
                for (Object s : Verifier.list(Verifier.value(a, "method"))) {
                    for (String mapped : selector((String) s, targets, hooked, where)) if (!selectors.contains(mapped)) selectors.add(mapped);
                }
                Mixins.set(a, "method", selectors);
            }
            if (a.desc.equals("Lcom/bawnorton/mixinsquared/TargetHandler;")) {
                report.warnings.add(where + " hooks another mod's mixin; its names were not checked");
            }
            descs(a, targets);
            if (Mixins.simple(a).equals("ModifyVariable") && Verifier.value(a, "name") != null) byName(where);
        }
        for (AnnotationNode a : Verifier.annotations(m)) {
            if (Mixins.injector(a)) for (AnnotationNode at : Mixins.points(a)) at(at, hooked, where);
        }
        for (AnnotationNode d : Mixins.definitions(m)) {
            for (String key : List.of("method", "field")) {
                List<Object> out = new ArrayList<>();
                for (Object s : Verifier.list(Verifier.value(d, key))) out.addAll(reference((String) s, key.equals("field"), hooked, where));
                if (!out.isEmpty()) Mixins.set(d, key, out);
            }
            for (Object l : Verifier.list(Verifier.value(d, "local"))) if (Verifier.value((AnnotationNode) l, "name") != null) byName(where);
        }
        for (int i = 0; i < Type.getArgumentTypes(m.desc).length; i++) {
            for (AnnotationNode p : Mixins.parameter(m, i)) {
                if (p.desc.equals(Mixins.EXTRAS + "sugar/Local;") && Verifier.value(p, "name") != null) byName(where);
            }
        }
    }

    private void byName(String where) {
        report.blockers.add(where + " picks a local variable by its source name, which the released game does not contain");
    }

    // ---- target methods ----

    private List<String> selector(String text, List<String> targets, List<MethodNode> hooked, String where) {
        if (MixinSelector.dynamic(text)) {
            if (text.startsWith("/")) report.blockers.add(where + " selects its target by a pattern over Mojang names: " + text);
            return List.of(text);
        }
        MixinSelector s = MixinSelector.parse(text);
        String desc = desc(s.desc());
        Set<String> out = new LinkedHashSet<>();
        for (String target : targets) {
            String inter = names.mapType(target);
            if (s.owner() != null && !s.owner().equals(target)) continue;
            if (!game.classes.containsKey(inter)) {
                out.add(foreign(s, target, desc));
                continue;
            }
            // A name without a descriptor means the first such method, so the search has to follow the game's own order.
            int limit = s.max() < 0 ? 1 : s.max();
            List<MethodNode> found = new ArrayList<>();
            for (MethodNode m : game.node(inter).methods) {
                boolean hit = (s.name() == null || s.name().equals(MixinGames.named(game).getOrDefault(m.name, m.name)))
                        && (desc == null || desc.equals(m.desc));
                if (hit && found.size() < limit) found.add(m);
            }
            hooked.addAll(found);
            for (MethodNode m : found) out.add(new MixinSelector(null, m.name, m.desc, 0, -1, tail(s, hooked, where)).toString());
        }
        // Left recognisable, so that the report shows what the mod asked for.
        return out.isEmpty() ? List.of(s.with(s.owner() == null ? null : names.mapType(s.owner()), s.name(), desc).toString()) : List.copyOf(out);
    }

    private String tail(MixinSelector s, List<MethodNode> hooked, String where) {
        return s.tail() == null ? null : reference(s.tail(), false, hooked, where).get(0);
    }

    /** Targets outside the game: only types need mapping, plus names inherited from the game. */
    private String foreign(MixinSelector s, String target, String desc) {
        String name = s.name();
        if (name != null) {
            ClassInfo c = lookup.apply(target);
            String raw = s.desc();
            if (raw == null && c != null) {
                raw = c.methods.keySet().stream().filter(k -> k.startsWith(name + "(")).findFirst().map(k -> k.substring(name.length())).orElse(null);
            }
            if (raw != null) return s.with(s.owner() == null ? null : names.mapType(s.owner()), names.mapMethodName(target, name, raw), desc).toString();
        }
        return s.with(s.owner() == null ? null : names.mapType(s.owner()), name, desc).toString();
    }

    private String desc(String d) {
        if (d == null) return null;
        try {
            return d.startsWith("(") ? names.mapMethodDesc(d) : names.mapDesc(d);
        } catch (RuntimeException e) {
            return d; // malformed; Mixin would reject it too
        }
    }

    // ---- injection points ----

    private void at(AnnotationNode at, List<MethodNode> hooked, String where) {
        List<Object> args = new ArrayList<>();
        for (Object o : Verifier.list(Verifier.value(at, "args"))) {
            String s = (String) o;
            int eq = s.indexOf('=');
            boolean type = s.startsWith("class=") || s.startsWith("classValue=");
            args.add(type ? s.substring(0, eq + 1) + names.mapType(Mixins.internal(s.substring(eq + 1))) : s);
        }
        if (!args.isEmpty()) Mixins.set(at, "args", args);
        String target = MixinPoints.target(at);
        if (target == null) return;
        String kind = MixinPoints.kind(at);
        if (kind.equals("NEW")) {
            Mixins.set(at, "target", newTarget(target));
            return;
        }
        List<String> refs = reference(target, kind.equals("FIELD"), hooked, where);
        if (refs.size() > 1) report.blockers.add(where + " hooks several different instructions with one name: " + target);
        Mixins.set(at, "target", refs.get(0));
    }

    private String newTarget(String target) {
        MixinSelector s = MixinSelector.parse(target);
        if (s.desc() != null && s.owner() == null && s.name() == null) return desc(s.desc());
        String owner = s.owner() != null ? s.owner() : s.name();
        String desc = desc(s.desc());
        return "L" + names.mapType(owner) + ";" + (s.owner() == null || s.name() == null ? "" : s.name()) + (desc == null ? "" : desc);
    }

    /** Maps a reference to a member that target methods use. Partial references are completed from their code. */
    private List<String> reference(String text, boolean field, List<MethodNode> hooked, String where) {
        MixinSelector s = MixinSelector.parse(text);
        String owner = s.owner() == null ? null : names.mapType(s.owner()), desc = desc(s.desc());
        if (s.name() == null) return List.of(s.with(owner, null, desc).toString());
        if (s.owner() != null && s.desc() != null) {
            String name = s.isField() ? names.mapFieldName(s.owner(), s.name(), s.desc()) : names.mapMethodName(s.owner(), s.name(), s.desc());
            return List.of(s.with(owner, name, desc).toString());
        }
        Map<String, String> named = MixinGames.named(game);
        Set<String> found = new LinkedHashSet<>();
        for (MethodNode m : hooked) {
            for (AbstractInsnNode i : m.instructions) {
                String o, n, d;
                if (!field && i instanceof MethodInsnNode c) {
                    o = c.owner;
                    n = c.name;
                    d = c.desc;
                } else if (field && i instanceof FieldInsnNode f) {
                    o = f.owner;
                    n = f.name;
                    d = f.desc;
                } else {
                    continue;
                }
                if (named.getOrDefault(n, n).equals(s.name()) && (owner == null || owner.equals(o)) && (desc == null || desc.equals(d))) found.add(n);
            }
        }
        if (found.isEmpty()) return List.of(s.with(owner, s.name(), desc).toString());
        return found.stream().map(n -> s.with(owner, n, desc).toString()).toList();
    }

    // ---- @Desc ----

    private void descs(AnnotationNode a, List<String> targets) {
        if (a.values == null) return;
        if (a.desc.equals(Mixins.MIXIN + "injection/Desc;")) {
            Object value = Verifier.value(a, "value");
            if (value instanceof String name && !name.isEmpty()) {
                Object owner = Verifier.value(a, "owner"), ret = Verifier.value(a, "ret");
                List<String> owners = owner instanceof Type t ? List.of(t.getInternalName()) : targets;
                Type r = ret instanceof Type t ? t : Type.VOID_TYPE;
                Type[] args = Verifier.list(Verifier.value(a, "args")).stream().map(o -> (Type) o).toArray(Type[]::new);
                String mapped = member(owners, name, Type.getMethodDescriptor(r, args), false);
                if (mapped.equals(name) && args.length == 0) mapped = member(owners, name, r.getDescriptor(), true);
                Mixins.set(a, "value", mapped);
            }
        }
        for (int i = 1; i < a.values.size(); i += 2) {
            for (Object v : Verifier.list(a.values.get(i))) if (v instanceof AnnotationNode n) descs(n, targets);
        }
    }

    // ---- configs ----

    /**
     * Inlines refmaps, and returns the mixin configs a neoforge.mods.toml declares and that would be active here.
     *
     * @param installed mod ids that will be present
     */
    static List<String> configs(Map<String, byte[]> files, Toml toml, Set<String> installed, Report report) {
        List<String> out = new ArrayList<>();
        for (Map<String, String> table : toml.tables("mixins")) {
            String config = table.get("config");
            if (config == null) continue;
            if (!files.containsKey(config)) {
                report.warnings.add("declares the mixin config " + config + ", which the jar does not contain");
                continue;
            }
            boolean wanted = true;
            for (String id : table.getOrDefault("requiredMods", "").split("[\\[\\]\",'\\s]+")) wanted &= id.isEmpty() || installed.contains(id);
            if (wanted) out.add(config);
            else report.warnings.add("left out mixin config " + config + ": it needs " + table.get("requiredMods"));
        }
        Mixins.inlineRefmaps(files, out);
        return out;
    }

    /** Mixin class names listed in the configs, in the form {@link Verifier#verify} takes. */
    static Map<String, Map<String, String>> listed(Map<String, byte[]> files, Collection<String> configs) {
        Map<String, Map<String, String>> out = new LinkedHashMap<>();
        for (String c : configs) for (String m : Mixins.listed(Mixins.json(files.get(c)))) out.put(m, Map.of());
        return out;
    }

    /** Declares the configs to Fabric, with the injector behaviour NeoForge's copy of Mixin uses by default. */
    static void declare(JsonObject fabricMeta, Collection<String> configs) {
        if (configs.isEmpty()) return;
        com.google.gson.JsonArray list = new com.google.gson.JsonArray();
        configs.forEach(list::add);
        fabricMeta.add("mixins", list);
        if (!fabricMeta.has("depends")) fabricMeta.add("depends", new JsonObject());
        fabricMeta.getAsJsonObject("depends").addProperty("fabricloader", ">=0.16.5");
    }
}
