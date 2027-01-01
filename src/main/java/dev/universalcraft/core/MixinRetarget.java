package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Points mixins at where their targets went. A target is only followed when a rule says so or when exactly one
 * candidate fits; every change is reported. Whatever stays unresolved is left as it was for {@link MixinVerifier} to
 * report.
 */
final class MixinRetarget {
    private final MixinGames games;
    private final Rules rules;
    private final Universe now;
    private final boolean neoforge;
    private final Report report;
    /** Renamed shadow members, "mixin.member" to new name; applied to the whole jar at the end. */
    private final Map<String, String> renamed = new HashMap<>();
    /** Shadow members that rules will translate, "mixin.member" to the target class. */
    private final Map<String, String> exposed = new HashMap<>();

    /** The classes of the jar being worked on. */
    private Map<String, byte[]> files;

    MixinRetarget(MixinGames games, Rules rules, Universe now, boolean neoforge, Report report) {
        this.games = games;
        this.rules = rules;
        this.now = now;
        this.neoforge = neoforge;
        this.report = report;
    }

    /** All passes over the classes of one jar, whose mixin classes are {@code listed}. */
    void apply(Map<String, byte[]> files, Set<String> listed) {
        this.files = files;
        for (String m : listed) files.computeIfPresent(m + ".class", (n, b) -> Mixins.edit(b, this::mixin));
        if (renamed.isEmpty() && exposed.isEmpty() && reads.isEmpty() && writes.isEmpty() && invokes.isEmpty()) return;
        files.replaceAll((n, b) -> n.endsWith(".class") && !n.startsWith("META-INF/") ? Mixins.edit(b, this::finish) : b);
    }

    private void note(String where, String from, String to, String why) {
        report.warnings.add("retargeted " + where + ": " + from + " -> " + to + " (" + why + ")");
    }

    private boolean mixin(ClassNode c) {
        // Before the filter: the class a mixin was written for may be gone altogether.
        List<String> all = Mixins.targets(c);
        if (all.size() == 1 && games.existed(all.get(0)) && moveMixin(c, all.get(0))) return true;
        List<String> targets = all.stream().filter(t -> games.exists(t) && games.existed(t)).toList();
        if (targets.isEmpty()) {
            // A class rule turned a game class that is gone into a stand-in: getter accessors of its fields read them
            // through get rules instead.
            List<String> standIns = all.stream().filter(t -> !games.exists(t) && games.existed(t) && now.get(t) != null).toList();
            if (standIns.isEmpty()) return false;
            boolean changed = false;
            for (MethodNode m : List.copyOf(c.methods)) {
                for (AnnotationNode a : List.copyOf(Verifier.annotations(m))) {
                    if (Mixins.accessor(a) && !a.desc.endsWith("/Invoker;")) changed |= accessor(c, m, a, standIns);
                }
            }
            return changed;
        }
        boolean changed = false;
        for (FieldNode f : List.copyOf(c.fields)) changed |= shadowField(c, f, targets);
        for (MethodNode m : List.copyOf(c.methods)) {
            for (AnnotationNode a : List.copyOf(Verifier.annotations(m))) {
                if (a.desc.equals(Mixins.MIXIN + "Shadow;")) changed |= shadowMethod(c, m, a, targets);
                else if (a.desc.equals(Mixins.MIXIN + "Overwrite;")) changed |= renameMethod(c, m, targets, "overwrite ");
                else if (Mixins.accessor(a)) changed |= accessor(c, m, a, targets);
                else if (Mixins.injector(a)) changed |= injector(c, m, a, targets);
            }
        }
        return changed;
    }

    // ---- members used by the mixin ----

    private static final String FIELD_WHY = "the only new field of its type, used in the same places";

    private boolean shadowField(ClassNode c, FieldNode f, List<String> targets) {
        AnnotationNode a = Verifier.find(Verifier.annotations(f), Mixins.MIXIN + "Shadow;");
        if (a == null || targets.size() != 1 || Verifier.value(a, "aliases") != null) return false;
        String t = targets.get(0), key = f.name + ":" + f.desc;
        if (MixinVerifier.field(games.now(t), List.of(f.name), f.desc) != null) return false;
        FieldNode to = field(t, f.name, f.desc);
        if (to != null) {
            note("shadow field " + c.name + "." + f.name, f.name, to.name + label(to.name), FIELD_WHY);
            renamed.put(c.name + "." + key, to.name);
            f.name = to.name;
            return true;
        }
        if (!rules.covers(t, key, now) || writes(c, f) && !rules.coversWrite(t, key, now)) return false;
        exposed.put(c.name + "." + key, t);
        return c.fields.remove(f);
    }

    /** Whether the mixin writes its shadow field {@code f} (a write a "get" rule cannot translate). */
    private static boolean writes(ClassNode c, FieldNode f) {
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof FieldInsnNode x && (x.getOpcode() == Opcodes.PUTFIELD || x.getOpcode() == Opcodes.PUTSTATIC)
                        && x.owner.equals(c.name) && x.name.equals(f.name) && x.desc.equals(f.desc)) return true;
            }
        }
        return false;
    }

    private boolean shadowMethod(ClassNode c, MethodNode m, AnnotationNode a, List<String> targets) {
        if (targets.size() != 1 || Verifier.value(a, "aliases") != null || Verifier.value(a, "prefix") != null
                || m.name.startsWith("shadow$")) return false;
        String t = targets.get(0), key = m.name + m.desc;
        if (MixinGames.method(games.now(t), m.name, m.desc) != null) return false;
        if (rules.covers(t, key, now)) {
            exposed.put(c.name + "." + key, t);
            return c.methods.remove(m);
        }
        if (renameMethod(c, m, targets, "shadow method ")) return true;
        // A shadow that no code calls only declares what is there. Mixin refuses the whole class when it is not.
        if (called(c.name, m.name, m.desc)) return false;
        report.warnings.add("removed unused shadow method " + c.name + "." + m.name + label(m.name) + ", which the game no longer has");
        return c.methods.remove(m);
    }

    /** Whether any code of the jar calls or refers to this method, through the class or one that inherits it. */
    private boolean called(String owner, String name, String desc) {
        List<ClassNode> classes = new ArrayList<>();
        for (var e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode c = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            classes.add(c);
        }
        Set<String> owners = new HashSet<>(Set.of(owner));
        for (boolean more = true; more; ) {
            more = false;
            for (ClassNode c : classes) {
                if ((owners.contains(c.superName) || c.interfaces.stream().anyMatch(owners::contains)) && owners.add(c.name)) more = true;
            }
        }
        for (ClassNode c : classes) {
            for (MethodNode m : c.methods) {
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof MethodInsnNode x && owners.contains(x.owner) && x.name.equals(name) && x.desc.equals(desc)) return true;
                    if (i instanceof InvokeDynamicInsnNode x) {
                        for (Object a : x.bsmArgs) {
                            if (a instanceof Handle h && owners.contains(h.getOwner()) && h.getName().equals(name) && h.getDesc().equals(desc)) return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean renameMethod(ClassNode c, MethodNode m, List<String> targets, String what) {
        if (targets.size() != 1 || MixinGames.method(games.now(targets.get(0)), m.name, m.desc) != null) return false;
        Match to = successor(targets.get(0), MixinGames.method(games.before(targets.get(0)), m.name, m.desc));
        if (to == null || !to.method.desc.equals(m.desc) || staticDiffers(to.method, m)) return false;
        note(what + c.name + "." + m.name, m.name, to.method.name + label(to.method.name), to.why);
        renamed.put(c.name + "." + m.name + m.desc, to.method.name);
        m.name = to.method.name;
        return true;
    }

    private boolean accessor(ClassNode c, MethodNode m, AnnotationNode a, List<String> targets) {
        String name = Mixins.accessed(m, a, targets);
        if (name == null || name.equals("<init>")) return false;
        String desc = Mixins.accessedDesc(m, a, name);
        Set<String> found = new LinkedHashSet<>();
        String why = FIELD_WHY;
        for (String t : targets) {
            if (a.desc.endsWith("/Invoker;")) {
                if (MixinGames.method(games.now(t), name, desc) != null) return false;
                if (invoke(c, m, targets, name, desc)) return true;
                Match to = successor(t, MixinGames.method(games.before(t), name, desc));
                if (to == null || !to.method.desc.equals(desc)) return false;
                found.add(to.method.name);
                why = to.why;
            } else {
                if (MixinVerifier.field(games.now(t), List.of(name), desc) != null) return false;
                FieldNode to = field(t, name, desc);
                if (to == null) return write(c, m, targets, name, desc) || read(c, m, targets, name, desc);
                found.add(to.name);
            }
        }
        if (found.size() != 1) return false;
        String to = found.iterator().next();
        Mixins.set(a, "value", to);
        note("accessor " + c.name + "." + m.name, name, to + label(to), why);
        return true;
    }

    /**
     * A getter accessor of an instance or static field that is gone but that a "get" rule translates: the accessor is
     * removed and its calls become reads of the field (after a cast to the target, for an instance field), which the
     * rule then turns into its shim.
     */
    private boolean read(ClassNode c, MethodNode m, List<String> targets, String name, String desc) {
        if (targets.size() != 1 || Type.getArgumentTypes(m.desc).length != 0
                || Type.getReturnType(m.desc) == Type.VOID_TYPE) return false;
        String t = targets.get(0);
        FieldNode old = MixinVerifier.field(games.before(t), List.of(name), desc);
        boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
        boolean covered = rules.covers(t, name + ":" + desc, now);
        // A class the game never had is a stand-in; a get rule for one of its fields is evidence enough.
        if (!covered || (old == null ? (games.exists(t) || games.existed(t)) && !neoforge
                : ((old.access & Opcodes.ACC_STATIC) != 0) != isStatic)) return false;
        reads.put(c.name + "." + m.name + m.desc, new String[] {t, name, desc});
        note("accessor " + c.name + "." + m.name, name, t + "." + name, "read through a get rule");
        return c.methods.remove(m);
    }

    /** A setter accessor of an instance field that is gone but that a "put" rule translates. */
    private boolean write(ClassNode c, MethodNode m, List<String> targets, String name, String desc) {
        if (targets.size() != 1 || (m.access & Opcodes.ACC_STATIC) != 0 || Type.getArgumentTypes(m.desc).length != 1
                || Type.getReturnType(m.desc) != Type.VOID_TYPE) return false;
        String t = targets.get(0);
        FieldNode old = MixinVerifier.field(games.before(t), List.of(name), desc);
        if (old == null || (old.access & Opcodes.ACC_STATIC) != 0 || !rules.coversWrite(t, name + ":" + desc, now)) return false;
        writes.put(c.name + "." + m.name + m.desc, new String[] {t, name, desc});
        note("accessor " + c.name + "." + m.name, name, t + "." + name, "write through a put rule");
        return c.methods.remove(m);
    }

    /**
     * client27: an invoker of an instance method that is gone but that a "call" rule answers: the invoker is removed and
     * its calls become calls of the method (after a cast to the target), which the rule then turns into its shim.
     */
    private boolean invoke(ClassNode c, MethodNode m, List<String> targets, String name, String desc) {
        if (targets.size() != 1 || (m.access & Opcodes.ACC_STATIC) != 0 || Type.getArgumentTypes(m.desc).length > 1
                || Type.getArgumentTypes(m.desc).length == 1 && Type.getArgumentTypes(m.desc)[0].getSize() != 1
                || !m.desc.equals(desc)) return false;
        String t = targets.get(0);
        MethodNode old = MixinGames.method(games.before(t), name, desc);
        if (old == null || (old.access & Opcodes.ACC_STATIC) != 0 || !rules.covers(t, name + desc, now)) return false;
        invokes.put(c.name + "." + m.name + m.desc, new String[] {t, name, desc});
        note("invoker " + c.name + "." + m.name, name, t + "." + name, "called through a call rule");
        return c.methods.remove(m);
    }

    /** Invoker accessors whose calls become calls a rule translates, "mixin.method desc" to {target, method, desc}. */
    private final Map<String, String[]> invokes = new HashMap<>();

    /** Getter accessors whose calls become field reads, "mixin.method desc" to {target, field, desc}. */
    private final Map<String, String[]> reads = new HashMap<>();

    /** Setter accessors whose calls become field writes, "mixin.method desc" to {target, field, desc}. */
    private final Map<String, String[]> writes = new HashMap<>();

    /** Follows renamed and rule-translated shadows into every class that uses them, such as a mixin's inner classes. */
    private boolean finish(ClassNode c) {
        boolean changed = false;
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i instanceof MethodInsnNode x && reads.containsKey(x.owner + "." + x.name + x.desc)) {
                    String[] r = reads.get(x.owner + "." + x.name + x.desc);
                    if (x.getOpcode() == Opcodes.INVOKESTATIC) {
                        m.instructions.set(x, new FieldInsnNode(Opcodes.GETSTATIC, r[0], r[1], r[2]));
                    } else {
                        AbstractInsnNode receiverCast = x.getPrevious();
                        while (receiverCast != null && receiverCast.getOpcode() < 0) {
                            receiverCast = receiverCast.getPrevious();
                        }
                        if (receiverCast instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST
                                && cast.desc.equals(x.owner)) {
                            m.instructions.remove(cast);
                        }
                        m.instructions.insertBefore(x, new TypeInsnNode(Opcodes.CHECKCAST, r[0]));
                        m.instructions.set(x, new FieldInsnNode(Opcodes.GETFIELD, r[0], r[1], r[2]));
                    }
                    changed = true;
                } else if (i instanceof MethodInsnNode x && writes.containsKey(x.owner + "." + x.name + x.desc)) {
                    String[] r = writes.get(x.owner + "." + x.name + x.desc);
                    m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                    m.instructions.insertBefore(x, new TypeInsnNode(Opcodes.CHECKCAST, r[0]));
                    m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                    m.instructions.set(x, new FieldInsnNode(Opcodes.PUTFIELD, r[0], r[1], r[2]));
                    changed = true;
                } else if (i instanceof MethodInsnNode x && invokes.containsKey(x.owner + "." + x.name + x.desc)) {
                    String[] r = invokes.get(x.owner + "." + x.name + x.desc);
                    boolean argument = Type.getArgumentTypes(x.desc).length == 1;
                    if (argument) m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                    m.instructions.insertBefore(x, new TypeInsnNode(Opcodes.CHECKCAST, r[0]));
                    if (argument) m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                    m.instructions.set(x, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r[0], r[1], r[2], false));
                    changed = true;
                } else if (i instanceof MethodInsnNode x) {
                    String key = x.owner + "." + x.name + x.desc, name = renamed.get(key), owner = exposed.get(key);
                    if (name != null) x.name = name;
                    if (owner != null) {
                        x.owner = owner;
                        x.itf = now.get(owner) != null && now.get(owner).isInterface();
                        if (x.getOpcode() == Opcodes.INVOKESPECIAL) x.setOpcode(Opcodes.INVOKEVIRTUAL);
                    }
                    changed |= name != null || owner != null;
                } else if (i instanceof FieldInsnNode x) {
                    String key = x.owner + "." + x.name + ":" + x.desc, name = renamed.get(key), owner = exposed.get(key);
                    if (name != null) x.name = name;
                    if (owner != null) x.owner = owner;
                    changed |= name != null || owner != null;
                }
            }
        }
        return changed;
    }

    private String label(String member) {
        String n = games.named(member);
        return n.equals(member) ? "" : " [" + n + "]";
    }

    private static boolean staticDiffers(MethodNode a, MethodNode b) {
        return ((a.access ^ b.access) & Opcodes.ACC_STATIC) != 0;
    }

    // ---- where members went ----

    /** The new field that took over, if exactly one field of this type went and one came, and the same code uses both. */
    private FieldNode field(String type, String name, String desc) {
        ClassNode was = games.before(type), is = games.now(type);
        FieldNode old = MixinVerifier.field(was, List.of(name), desc);
        if (old == null || is == null) return null;
        List<FieldNode> gone = without(was, is, desc), come = without(is, was, desc);
        if (gone.size() != 1 || come.size() != 1) return null;
        FieldNode to = come.get(0);
        if (((old.access ^ to.access) & Opcodes.ACC_STATIC) != 0) return null;
        Set<String> a = users(was, name, desc), b = users(is, to.name, desc);
        Set<String> both = new HashSet<>(a);
        both.retainAll(b);
        a.addAll(b);
        // One shared user is not enough: nearly every field is set in the constructor.
        return both.size() >= 2 && both.size() * 2 >= a.size() ? to : null;
    }

    private static List<FieldNode> without(ClassNode c, ClassNode other, String desc) {
        return c.fields.stream().filter(f -> f.desc.equals(desc) && MixinVerifier.field(other, List.of(f.name), desc) == null).toList();
    }

    private Set<String> users(ClassNode c, String name, String desc) {
        Set<String> out = new HashSet<>();
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof FieldInsnNode f && f.owner.equals(c.name) && f.name.equals(name) && f.desc.equals(desc)) out.add(games.named(m.name));
            }
        }
        return out;
    }

    private record Match(MethodNode method, String why, List<String> down) { }

    /** The method that continues {@code old} in the target version, or null without a convincing one. */
    private Match successor(String type, MethodNode old) {
        if (old == null) return null;
        ClassNode was = games.before(type), is = games.now(type);
        Rules.Adapted rule = rules.adapted(type, old.name + old.desc, now);
        if (rule != null) {
            MethodNode m = MixinGames.method(is, rule.name(), rule.desc());
            if (m != null) return new Match(m, "translation rule", rule.down());
        }
        boolean init = old.name.equals("<init>");
        Set<String> before = MixinGames.keys(was);
        List<MethodNode> fresh = is.methods.stream().filter(m -> !before.contains(m.name + m.desc) && !m.name.equals("<clinit>")
                && m.name.equals("<init>") == init && !staticDiffers(m, old)
                && ((m.access ^ old.access) & Opcodes.ACC_BRIDGE) == 0).toList();
        if (!init) {
            List<MethodNode> same = fresh.stream().filter(m -> m.name.equals(old.name)).toList();
            if (same.size() == 1) return new Match(same.get(0), "same method, new parameters", null);
        }
        String named = games.named(old.name);
        double enough = games.evidence(old) < 4 ? 2 : 0.7;
        if (named.startsWith("lambda$")) {
            String prefix = named.substring(0, named.lastIndexOf('$') + 1);
            List<MethodNode> same = fresh.stream().filter(m -> games.named(m.name).startsWith(prefix)).toList();
            if (!same.isEmpty()) fresh = same;
        } else {
            // If several overloads went, the name alone does not tell which became which.
            long gone = was.methods.stream().filter(m -> games.named(m.name).equals(named) && MixinGames.method(is, m.name, m.desc) == null).count();
            List<MethodNode> same = fresh.stream().filter(m -> games.named(m.name).equals(named)).toList();
            if (same.size() == 1 && gone == 1 && (games.likeness(old, same.get(0)) >= 0.35 || games.evidence(old) < 4)) {
                return new Match(same.get(0), init ? "the only constructor that changed" : "Mojang kept the name", null);
            }
            if (!same.isEmpty()) {
                fresh = same;
                if (enough < 1) enough = 0.6;
            }
        }
        List<MethodNode> ranked = fresh.stream().sorted(Comparator.comparingDouble((MethodNode m) -> -games.likeness(old, m))).toList();
        if (ranked.isEmpty()) return null;
        double best = games.likeness(old, ranked.get(0)), next = ranked.size() < 2 ? 0 : games.likeness(old, ranked.get(1));
        if (best < enough || best - next < 0.15) return null;
        return new Match(ranked.get(0), Math.round(best * 100) + "% the same code", null);
    }

    /**
     * NeoForge gives some game methods extra parameters, and numbers lambdas differently because it recompiles the
     * game. Finds the original method behind such a selector. Its arguments may be fewer than the handler expects.
     */
    private MethodNode unpatched(ClassNode was, MixinSelector s) {
        if (!neoforge || s.name() == null || was == null) return null;
        List<MethodNode> all;
        if (s.name().startsWith("lambda$") && s.name().lastIndexOf('$') > 7) {
            String prefix = s.name().substring(0, s.name().lastIndexOf('$') + 1);
            all = was.methods.stream().filter(m -> games.named(m.name).startsWith(prefix) && (s.desc() == null || s.desc().equals(m.desc))).toList();
        } else {
            if (s.desc() == null || s.isField()) return null;
            List<Type> wanted = List.of(Type.getArgumentTypes(s.desc()));
            all = was.methods.stream().filter(m -> games.named(m.name).equals(games.named(s.name()))
                    && Type.getReturnType(m.desc).equals(Type.getReturnType(s.desc()))
                    && within(List.of(Type.getArgumentTypes(m.desc)), wanted)).toList();
        }
        return all.size() == 1 ? all.get(0) : null;
    }

    /** Whether {@code few} is {@code many} with some entries left out. */
    static boolean within(List<Type> few, List<Type> many) {
        int i = 0;
        for (Type t : many) if (i < few.size() && few.get(i).equals(t)) i++;
        return i == few.size() && few.size() < many.size();
    }

    // ---- injectors ----

    /** One method an injector hooked, and the one it should hook now. {@code args} is what its handler was written for. */
    private record Pair(String type, MethodNode old, MethodNode to, Type[] args, String why, List<String> down) {
        boolean resized() {
            return !Arrays.equals(args, Type.getArgumentTypes(to.desc));
        }
    }

    private boolean injector(ClassNode c, MethodNode m, AnnotationNode a, List<String> targets) {
        List<Pair> pairs = new ArrayList<>();
        Map<String, Set<String>> selectors = new LinkedHashMap<>();
        Set<String> notes = new LinkedHashSet<>();
        for (Object o : Verifier.list(Verifier.value(a, "method"))) {
            String raw = (String) o;
            if (MixinSelector.dynamic(raw)) return false;
            MixinSelector s = MixinSelector.parse(raw);
            Set<String> out = selectors.computeIfAbsent(raw, k -> new LinkedHashSet<>());
            for (String t : targets) {
                if (s.owner() != null && !s.owner().equals(t)) continue;
                List<MethodNode> old = MixinGames.select(games.before(t), s), is = MixinGames.select(games.now(t), s);
                if (!is.isEmpty()) {
                    out.add(raw);
                    for (MethodNode n : is) {
                        MethodNode was = old.stream().filter(x -> x.name.equals(n.name) && x.desc.equals(n.desc)).findFirst()
                                .orElse(old.size() == 1 && is.size() == 1 ? old.get(0) : null);
                        if (was != null) pairs.add(new Pair(t, was, n, Type.getArgumentTypes(was.desc), "", null));
                    }
                    continue;
                }
                MethodNode original = old.isEmpty() ? unpatched(games.before(t), s) : null;
                for (MethodNode was : original != null ? List.of(original) : old) {
                    MethodNode same = MixinGames.method(games.now(t), was.name, was.desc);
                    Match to = same != null ? new Match(same, "the game's own form of a method NeoForge changed", null) : successor(t, was);
                    if (to == null) continue;
                    boolean wider = original != null && s.desc() != null;
                    pairs.add(new Pair(t, was, to.method, Type.getArgumentTypes(wider ? s.desc() : was.desc), to.why, wider ? null : to.down));
                    out.add(to.method.name + to.method.desc);
                    notes.add(raw + " -> " + to.method.name + to.method.desc + label(to.method.name) + " (" + to.why + ")");
                }
            }
        }
        if (pairs.isEmpty()) return false;
        List<Runnable> points = points(m, a, pairs, notes);
        boolean turnStatic = false;
        if (points == null && pairs.size() == 1 && selectors.size() == 1 && returnsFit(m, pairs.getFirst(), false)
                && wrapConstructor(c, m, a, pairs.getFirst().to, rules)) {
            notes.add("adjusted wrapped constructor and its Operation.call arguments");
            points = List.of();
        }
        if (points == null) {
            Pair into = extracted(m, a, pairs);
            if (into == null) return false;
            pairs = List.of(into);
            selectors.replaceAll((k, v) -> new LinkedHashSet<>(Set.of(into.to.name + into.to.desc)));
            notes.add(into.old.name + " -> " + into.to.name + into.to.desc + label(into.to.name) + " (" + into.why + ")");
            points = List.of();
            turnStatic = staticDiffers(into.to, into.old) && (m.access & Opcodes.ACC_STATIC) == 0;
        }
        boolean resized = pairs.stream().anyMatch(Pair::resized);
        if (notes.isEmpty() && !resized) return false;
        for (Pair p : pairs) if (!returnsFit(m, p, turnStatic)) return false;
        if (pairs.stream().anyMatch(p -> deferred(p.old.desc, p.to.desc)) || notes.stream().anyMatch(MixinRetarget::deferredPoint)) {
            // Skipping the call still works; anything else would run at a time when nothing is being drawn.
            if (!Boolean.TRUE.equals(Verifier.value(a, "cancellable"))) {
                report.warnings.add("not retargeted mixin " + c.name + "." + m.name
                        + ": its target now queues what it used to draw at once, so the hook would run at the wrong time");
                return false;
            }
        }
        // Where the handler takes local variables, find out which they are now, while the old hook can still be seen.
        boolean captures = captures(m, a);
        List<AbstractInsnNode> were = captures ? pairs.stream().map(p -> oldHook(a, p.old)).toList() : List.of();
        Locals locals = null;
        if (captures && !points.isEmpty()) {
            List<AnnotationNode> ats = Mixins.points(a);
            List<List<Object>> saved = ats.stream().map(at -> (List<Object>) new ArrayList<>(at.values)).toList();
            points.forEach(Runnable::run);
            locals = locals(m, a, pairs, were);
            for (int i = 0; i < ats.size(); i++) ats.get(i).values = saved.get(i);
            // Left alone, the verifier reports the hook as lost; retargeted, Mixin would fail on it at startup.
            if (locals == null) return false;
        } else if (captures && resized) {
            locals = locals(m, a, pairs, were);
        }
        if (resized && !resize(c, m, a, pairs, notes)) return false;

        points.forEach(Runnable::run);
        if (locals != null && locals.moved()) relocate(c, a, locals, notes);
        if (turnStatic) makeStatic(m);
        List<Object> list = new ArrayList<>();
        selectors.forEach((raw, to) -> {
            if (to.isEmpty()) list.add(raw);
            for (String s : to) if (!list.contains(s)) list.add(s);
        });
        Mixins.set(a, "method", list);
        for (Pair p : pairs) if (p.old != p.to) games.successors.put(p.type + "." + p.to.name + p.to.desc, p.old);
        if (!notes.isEmpty()) report.warnings.add("retargeted mixin " + c.name + "." + m.name + ": " + String.join("; ", notes));
        return true;
    }

    /** Since 1.21.9 many renderers hand work to a SubmitNodeCollector instead of drawing to a MultiBufferSource. */
    static boolean deferred(String was, String is) {
        return was.contains("Lnet/minecraft/class_4597") && !is.contains("Lnet/minecraft/class_4597") && is.contains("Lnet/minecraft/class_11659;");
    }

    private static boolean deferredPoint(String note) {
        String[] sides = note.split(" -> ");
        return note.startsWith("at ") && sides.length == 2 && deferred(sides[0], sides[1]);
    }

    /** The locals a capturing handler now has to declare, and which of them is each one it was written for. */
    private record Locals(Type[] now, int[] from) {
        boolean moved() {
            for (int i = 0; i < from.length; i++) if (from[i] != i) return true;
            return from.length != now.length;
        }
    }

    private static boolean captures(MethodNode m, AnnotationNode a) {
        return Mixins.simple(a).equals("Inject") && Verifier.value(a, "locals") instanceof String[] mode && !mode[1].equals("NO_CAPTURE")
                && localCount(m) > 0;
    }

    /** How many captured locals follow the callback in a handler. */
    private static int localCount(MethodNode m) {
        Type[] params = Type.getArgumentTypes(m.desc);
        int count = 0;
        for (int i = Mixins.callback(params) + 1; i > 0 && i < params.length && !Mixins.sugar(m, i); i++) count++;
        return count;
    }

    /**
     * Matches each captured local to the one of the same type at the new hooks, or returns null when that would be a
     * guess: its type has to have named one local there before, and name one now.
     */
    private Locals locals(MethodNode m, AnnotationNode a, List<Pair> pairs, List<AbstractInsnNode> were) {
        Type[] params = Type.getArgumentTypes(m.desc);
        int first = Mixins.callback(params) + 1, count = localCount(m);
        Locals found = null;
        for (int p = 0; p < pairs.size(); p++) {
            AbstractInsnNode is = hook(a, pairs.get(p).to);
            if (were.get(p) == null || is == null) return null;
            List<String> x = MixinLocals.at(pairs.get(p).type, pairs.get(p).to, is);
            List<String> y = MixinLocals.at(pairs.get(p).type, pairs.get(p).old, were.get(p));
            if (x == null || y == null || y.size() < count) return null;
            int[] from = new int[count];
            int take = 0;
            for (int i = 0; i < count; i++) {
                String type = params[first + i].getDescriptor();
                type = type.length() == 1 && "ZBCS".contains(type) ? "I" : type;
                if (java.util.Collections.frequency(y.subList(0, count), y.get(i)) != 1 || java.util.Collections.frequency(y, y.get(i)) != 1) {
                    // Several of one type: only where nothing moved.
                    if (x.size() < count || !x.subList(0, count).equals(y.subList(0, count))) return null;
                    from[i] = i;
                } else {
                    if (java.util.Collections.frequency(x, type) != 1) return null;
                    from[i] = x.indexOf(type);
                }
                take = Math.max(take, from[i] + 1);
            }
            Locals mine = new Locals(x.subList(0, take).stream().map(Type::getType).toArray(Type[]::new), from);
            // Primitives lose their exact type in the analysis, which the handler's own parameters keep.
            for (int i = 0; i < count; i++) mine.now[from[i]] = params[first + i];
            if (found != null && !(Arrays.equals(found.now, mine.now) && Arrays.equals(found.from, mine.from))) return null;
            found = mine;
        }
        return found;
    }

    /** Puts a forwarding handler in front of the one that carries {@code a}, to reorder its captured locals. */
    private void relocate(ClassNode c, AnnotationNode a, Locals locals, Set<String> notes) {
        MethodNode h = c.methods.stream().filter(n -> Verifier.annotations(n).contains(a)).findFirst().orElseThrow();
        MethodNode w = MixinHandlers.relocal(c, h, Mixins.callback(Type.getArgumentTypes(h.desc)) + 1, locals.now, locals.from);
        games.relocated.add(c.name + "." + w.name + w.desc);
        notes.add("captured locals taken as " + Arrays.stream(locals.now).map(Type::getDescriptor).reduce("", String::concat));
    }

    /** Fits the handler to its targets' new arguments. One handler serves them all, so they have to agree on them. */
    private boolean resize(ClassNode c, MethodNode m, AnnotationNode a, List<Pair> pairs, Set<String> notes) {
        MixinHandlers.Plan plan = null;
        Mixins.Shape shape = null;
        Type[] args = null;
        boolean inject = Mixins.simple(a).equals("Inject");
        if (inject && Mixins.callback(Type.getArgumentTypes(m.desc)) == 0) return true; // takes no arguments
        if (Mixins.simple(a).equals("WrapMethod")) return false; // its Operation expects the old arguments back
        for (Pair p : pairs) {
            shape = MixinVerifier.shape(m, a, hook(a, p.old));
            if (shape.first() < 0) return false;
            int first = shape.first();
            Type[] to = Type.getArgumentTypes(p.to.desc);
            MixinHandlers.Plan mine = MixinHandlers.plan(p.args, to, shape.captured(), p.down, i -> MixinHandlers.uses(m, first + i));
            if (mine == null || plan != null && !(plan.equals(mine) && Arrays.equals(args, to))) return false;
            plan = mine;
            args = to;
        }
        if (plan.unchanged() && !(inject && args.length != shape.captured())) return true;
        if (MixinHandlers.forward(c, m, shape, plan, args, inject, rules) == null) return false;
        notes.add("handler adjusted to " + Arrays.stream(args).map(Type::getDescriptor).reduce("", String::concat));
        return true;
    }

    /** The instruction that decides how a handler's parameters split up. */
    private static AbstractInsnNode hook(AnnotationNode a, MethodNode target) {
        for (AnnotationNode at : Mixins.points(a)) {
            MixinPoints.Found f = MixinPoints.find(target, at);
            if (f != null && f.count() > 0) return f.chosen().get(0);
        }
        return null;
    }

    private static boolean returnsFit(MethodNode m, Pair p, boolean turnStatic) {
        boolean instanceOnly = (m.access & Opcodes.ACC_STATIC) == 0 && !turnStatic;
        return Type.getReturnType(p.old.desc).equals(Type.getReturnType(p.to.desc))
                && !(instanceOnly && (p.to.access & Opcodes.ACC_STATIC) != 0);
    }

    // ---- whole mixins that moved to another class ("hook" rules) ----

    /** "owner.name(desc)ret" or "owner.name:desc", as "hook" rules write members. */
    private static String plain(MixinSelector s) {
        return s.owner() + "." + s.name() + (s.isField() ? ":" : "") + s.desc();
    }

    /** "J:5" for a {@code @Constant(longValue = 5)}, as "hook" rules write constants; null for other kinds. */
    private static String constant(AnnotationNode at) {
        if (!at.desc.endsWith("/Constant;")) return null;
        for (String[] k : new String[][] {{"intValue", "I"}, {"floatValue", "F"}, {"longValue", "J"}, {"doubleValue", "D"}}) {
            Object v = Verifier.value(at, k[0]);
            if (v != null) return k[1] + ":" + v;
        }
        return null;
    }

    /** One injector of a mixin that moves: what to write into its annotations, and whether its handler turns static. */
    private record Move(MethodNode handler, AnnotationNode injector, AnnotationNode at, List<MethodNode> to, String now, Type[] params,
                        boolean toStatic) { }

    /**
     * Moves a mixin to the class that now holds everything it hooked. Only when every member of the mixin that concerns
     * its target is an injector with one hook that a rule moved to that same class, and no handler needs the old one.
     */
    private boolean moveMixin(ClassNode c, String type) {
        if (c.fields.stream().anyMatch(f -> Verifier.find(Verifier.annotations(f), Mixins.MIXIN + "Shadow;") != null)) return false;
        String to = null;
        List<Move> moves = new ArrayList<>();
        for (MethodNode m : c.methods) {
            for (AnnotationNode a : Verifier.annotations(m)) {
                if (a.desc.equals(Mixins.MIXIN + "Shadow;") || a.desc.equals(Mixins.MIXIN + "Overwrite;") || Mixins.accessor(a)) return false;
                if (!Mixins.injector(a)) continue;
                List<AnnotationNode> points = Mixins.points(a);
                List<?> selectors = Verifier.list(Verifier.value(a, "method"));
                if (points.size() != 1 || selectors.size() != 1 || MixinSelector.dynamic((String) selectors.get(0))) return false;
                AnnotationNode at = points.get(0);
                MixinSelector from = MixinSelector.parse((String) selectors.get(0));
                String constant = constant(at), target = MixinPoints.target(at);
                // "@n" in a rule: the hook of that occurrence, and only that one.
                int ordinal = Verifier.value(at, "ordinal") instanceof Integer i ? i : -1;
                Rules.Hook hook = rules.hook(type + "." + from.name(), w -> ordinal(w) == ordinal && (constant != null ? withoutOrdinal(w).equals(constant)
                        : target != null && w.indexOf('.') > 0 && matches(MixinSelector.parse(target), withoutOrdinal(w))));
                if (hook == null || to != null && !to.equals(hook.owner()) || !games.exists(hook.owner())) return false;
                to = hook.owner();
                // What is still where it was stays.
                for (MethodNode n : games.exists(type) ? MixinGames.select(games.now(type), from) : List.<MethodNode>of()) {
                    MixinPoints.Found f = MixinPoints.find(n, at);
                    if (f != null && f.count() > 0) return false;
                }
                Move move = plan(m, a, at, hook);
                if (move == null) return false;
                moves.add(move);
            }
        }
        if (moves.isEmpty()) return false;
        String into = to;
        for (Move move : moves) move(c, type, into, move);
        AnnotationNode mixin = Mixins.mixin(c);
        for (int i = mixin.values.size() - 2; i >= 0; i -= 2) {
            if (mixin.values.get(i).equals("targets")) {
                mixin.values.remove(i + 1);
                mixin.values.remove(i);
            }
        }
        Mixins.set(mixin, "value", new ArrayList<>(List.of(Type.getObjectType(into))));
        return true;
    }

    private static int ordinal(String what) {
        int at = what.lastIndexOf('@');
        return at < 0 ? -1 : Integer.parseInt(what.substring(at + 1));
    }

    private static String withoutOrdinal(String what) {
        int at = what.lastIndexOf('@');
        return at < 0 ? what : what.substring(0, at);
    }

    private static boolean matches(MixinSelector at, String member) {
        int dot = member.indexOf('.'), paren = member.indexOf('('), colon = member.indexOf(':');
        int end = paren >= 0 ? paren : colon;
        return at.matches(member.substring(0, dot), member.substring(dot + 1, end), member.substring(paren >= 0 ? paren : colon + 1));
    }

    private Move plan(MethodNode m, AnnotationNode a, AnnotationNode at, Rules.Hook hook) {
        ClassNode owner = games.now(hook.owner());
        String kind = Mixins.simple(a);
        boolean constant = constant(at) != null;
        List<MethodNode> to = new ArrayList<>();
        AbstractInsnNode found = null;
        for (String name : hook.methods()) {
            for (MethodNode n : owner.methods) {
                if (!n.name.equals(name)) continue;
                for (AbstractInsnNode i : n.instructions) {
                    boolean hit = constant ? i instanceof org.objectweb.asm.tree.LdcInsnNode l && constant(l.cst).equals(withoutOrdinal(hook.now()))
                            : ref(i) != null && plain(ref(i)).equals(withoutOrdinal(hook.now()));
                    if (!hit) continue;
                    found = i;
                    to.add(n);
                    break;
                }
            }
        }
        if (to.isEmpty()) return null;
        boolean isStatic = (to.get(0).access & Opcodes.ACC_STATIC) != 0, was = (m.access & Opcodes.ACC_STATIC) != 0;
        for (MethodNode n : to) if ((n.access & Opcodes.ACC_STATIC) != 0 != isStatic) return null;
        if (was && !isStatic) return null;
        Type[] params = Type.getArgumentTypes(m.desc);
        // The handler may take only what the hooked instruction consumes; the old method's arguments are gone.
        List<Type> operands = constant ? List.of(Type.getReturnType(m.desc)) : MixinVerifier.operands(found);
        if (operands == null || !constant && !kind.equals("Redirect") || params.length != operands.size()) return null;
        boolean toStatic = isStatic && !was;
        if (toStatic && uses(m, 0)) return null;
        // A receiver of another type only if the handler does not look at it.
        for (int i = 0, slot = was ? 0 : 1; i < params.length; slot += params[i].getSize(), i++) {
            if (!params[i].equals(operands.get(i))) {
                if (uses(m, slot)) return null;
                params[i] = operands.get(i);
            }
        }
        return new Move(m, a, at, to, hook.now(), params, toStatic);
    }

    /** Turns a handler that never uses its object into a static one. */
    private static void makeStatic(MethodNode m) {
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof org.objectweb.asm.tree.VarInsnNode v) v.var--;
            else if (i instanceof org.objectweb.asm.tree.IincInsnNode inc) inc.var--;
        }
        m.access |= Opcodes.ACC_STATIC;
        m.maxLocals = Math.max(0, m.maxLocals - 1);
        m.localVariables = null;
    }

    private static String constant(Object value) {
        return (value instanceof Integer ? "I" : value instanceof Float ? "F" : value instanceof Long ? "J"
                : value instanceof Double ? "D" : "?") + ":" + value;
    }

    private static boolean uses(MethodNode m, int slot) {
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof org.objectweb.asm.tree.VarInsnNode v && v.var == slot
                    || i instanceof org.objectweb.asm.tree.IincInsnNode inc && inc.var == slot) return true;
        }
        return false;
    }

    private void move(ClassNode c, String from, String into, Move move) {
        MethodNode m = move.handler;
        if (move.toStatic) makeStatic(m);
        m.desc = Type.getMethodDescriptor(Type.getReturnType(m.desc), move.params);
        m.signature = null;
        m.localVariables = null;
        List<Object> selectors = new ArrayList<>();
        for (MethodNode n : move.to) selectors.add(n.name + n.desc);
        Mixins.set(move.injector, "method", selectors);
        if (constant(move.at) == null) {
            String now = withoutOrdinal(move.now);
            int dot = now.indexOf('.');
            Mixins.set(move.at, "target", "L" + now.substring(0, dot) + ";" + now.substring(dot + 1));
        }
        if (ordinal(move.now) >= 0) Mixins.set(move.at, "ordinal", ordinal(move.now));
        report.warnings.add("retargeted mixin " + c.name + "." + m.name + ": " + from + " -> " + into + "." + selectors
                + " (the game does this there now)");
    }

    // ---- injection points ----

    /**
     * Handle an explicit constructor hook that lost reference arguments. The old wrapper still gets every
     * parameter, with null in the removed positions. When it calls the original operation we must also
     * remove those positions from its varargs, including when the wrapper changed a surviving argument.
     */
    static boolean wrapConstructor(ClassNode c, MethodNode m, AnnotationNode a, MethodNode target, Rules rules) {
        if (!Mixins.simple(a).equals("WrapOperation") || Mixins.points(a).size() != 1 || Verifier.value(a, "slice") != null) return false;
        AnnotationNode at = Mixins.points(a).getFirst();
        String selector = MixinPoints.target(at);
        if (!MixinPoints.kind(at).equals("NEW") || selector == null || !selector.startsWith("(")) return false;
        String owner = MixinSelector.parse(selector).newType();
        String key = owner + ".<init>";
        String old = selector.substring(0, selector.indexOf(')') + 1) + "V";
        Rules.Hook hook = rules.hook("*", (key + old)::equals);
        if (hook == null || !hook.owner().equals("*") || !hook.now().startsWith(key + "(")) return false;
        String next = hook.now().substring(key.length());
        String updated = next.substring(0, next.indexOf(')') + 1) + "L" + owner + ";";
        if (MixinPoints.find(target, at, MixinSelector.parse(updated)).count() != 1) return false;

        Type[] before = Type.getArgumentTypes(old), after = Type.getArgumentTypes(next);
        String operation = Mixins.EXTRAS + "injector/wrapoperation/Operation;";
        if (before.length <= after.length || !m.desc.equals(selector.replace(")", operation + ")"))) return false;
        var plan = MixinHandlers.plan(before, after, before.length, null, i -> false);
        List<Integer> retained = new ArrayList<>();
        for (int i = 0; i < before.length; i++) {
            String source = plan.sources().get(i);
            if (source == null) {
                if (before[i].getSort() < Type.ARRAY) return false;
            } else {
                if (!source.equals("$" + retained.size())) return false;
                retained.add(i);
            }
        }
        if (retained.size() != after.length) return false;
        MethodInsnNode invoke = null;
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof MethodInsnNode call && call.owner.equals(Type.getType(operation).getInternalName())) {
                if (invoke != null || !call.name.equals("call") || !call.desc.equals("([Ljava/lang/Object;)Ljava/lang/Object;")) return false;
                invoke = call;
            }
        }
        var shape = new Mixins.Shape(Type.getArgumentTypes(m.desc), 0, before.length);
        if (invoke == null || MixinHandlers.forward(c, m, shape, plan, after, true, rules) == null) return false;
        int array = m.maxLocals++;
        var project = new InsnList();
        project.add(new VarInsnNode(Opcodes.ASTORE, array));
        project.add(new LdcInsnNode(retained.size()));
        project.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        for (int i = 0; i < retained.size(); i++) {
            project.add(new InsnNode(Opcodes.DUP));
            project.add(new LdcInsnNode(i));
            project.add(new VarInsnNode(Opcodes.ALOAD, array));
            project.add(new LdcInsnNode(retained.get(i)));
            project.add(new InsnNode(Opcodes.AALOAD));
            project.add(new InsnNode(Opcodes.AASTORE));
        }
        m.maxStack += 4;
        m.instructions.insertBefore(invoke, project);
        Mixins.set(at, "target", updated);
        return true;
    }

    /** Edits that bring every {@code @At} back to life, or null if one of them cannot be. */
    private List<Runnable> points(MethodNode m, AnnotationNode a, List<Pair> pairs, Set<String> notes) {
        List<Runnable> out = new ArrayList<>();
        Set<String> found = new LinkedHashSet<>();
        for (AnnotationNode at : Mixins.points(a)) {
            Set<MixinSelector> to = new LinkedHashSet<>();
            boolean lost = false, kept = false;
            for (Pair p : pairs) {
                MixinPoints.Found was = before(p.old, at), is = MixinPoints.find(p.to, at);
                if (was == null || is == null || was.count() == 0) continue;
                if (is.count() > 0) {
                    kept = true;
                    continue;
                }
                lost = true;
                MixinSelector s = is.all().isEmpty() ? replacement(m, a, at, p, was) : null;
                if (s == null) return null;
                to.add(s);
            }
            if (!lost) continue;
            if (kept || to.size() != 1) return null;
            MixinSelector s = to.iterator().next();
            found.add("at " + MixinPoints.target(at) + " -> " + s + (s.name() == null ? "" : label(s.name())));
            out.add(() -> Mixins.set(at, "target", s.toString()));
        }
        notes.addAll(found);
        return out;
    }

    /**
     * The hooked instruction in the mod's own version of the method. That version is shown with the class rules applied,
     * which the mixin's annotations only get later, so a target naming a replaced class is also looked up renamed.
     */
    private MixinPoints.Found before(MethodNode old, AnnotationNode at) {
        MixinPoints.Found f = MixinPoints.find(old, at);
        String target = MixinPoints.target(at);
        if (f == null || f.count() > 0 || target == null) return f;
        MixinSelector s = MixinSelector.parse(target);
        if (s.owner() == null || s.desc() == null || s.isField()) return f;
        Remapper classes = rules.after(new SimpleRemapper(Map.of()), games.to.classes);
        return MixinPoints.find(old, at, MixinSelector.of(classes.mapType(s.owner()), s.name(), classes.mapMethodDesc(s.desc())));
    }

    private AbstractInsnNode oldHook(AnnotationNode a, MethodNode target) {
        for (AnnotationNode at : Mixins.points(a)) {
            MixinPoints.Found f = before(target, at);
            if (f != null && f.count() > 0) return f.chosen().get(0);
        }
        return null;
    }

    /** The instruction that now stands where {@code was} stood. */
    private MixinSelector replacement(MethodNode m, AnnotationNode a, AnnotationNode at, Pair p, MixinPoints.Found was) {
        String target = MixinPoints.target(at);
        if (target == null) return null;
        AbstractInsnNode old = was.chosen().get(0);
        if (old instanceof TypeInsnNode t && MixinPoints.kind(at).equals("NEW")) {
            if (MixinSelector.parse(target).desc() == null || !Mixins.simple(a).equals("Inject")) return null;
            MixinSelector plain = MixinSelector.of(t.desc, null, null);
            MixinPoints.Found is = MixinPoints.find(p.to, at, plain);
            return is.count() > 0 && is.all().size() == MixinPoints.find(p.old, at, plain).all().size() ? plain : null;
        }
        Map<MixinSelector, AbstractInsnNode> found = new HashMap<>();
        for (AbstractInsnNode i : p.to.instructions) {
            if (i.getClass() == old.getClass() && ref(i) != null && continues(old, i, p)) found.put(ref(i), i);
        }
        if (found.size() != 1) return null;
        MixinSelector s = found.keySet().iterator().next();
        MixinPoints.Found again = MixinPoints.find(p.to, at, s);
        if (again == null || again.count() == 0 || again.ordinal() >= 0 && again.all().size() != was.all().size()) return null;
        return fits(m, a, old, found.get(s)) ? s : null;
    }

    private static MixinSelector ref(AbstractInsnNode i) {
        return i instanceof MethodInsnNode c ? MixinSelector.of(c.owner, c.name, c.desc)
                : i instanceof FieldInsnNode f ? MixinSelector.of(f.owner, f.name, f.desc) : null;
    }

    private boolean continues(AbstractInsnNode was, AbstractInsnNode is, Pair p) {
        MixinSelector a = ref(was), b = ref(is);
        if (was instanceof FieldInsnNode && was.getOpcode() != is.getOpcode()) return false;
        // Only something the old code did not already do can be a replacement.
        for (AbstractInsnNode i : p.old.instructions) if (b.equals(ref(i))) return false;
        Rules.Hook instead = rules.hook("*", w -> w.equals(plain(a)));
        if (instead != null) return instead.now().equals(plain(b));
        if (was instanceof MethodInsnNode) {
            Rules.Adapted r = rules.adapted(a.owner(), a.name() + a.desc(), now);
            if (r != null) return r.name().equals(b.name()) && r.desc().equals(b.desc());
        }
        if (a.name().equals("<init>") || b.name().equals("<init>")) return a.name().equals(b.name()) && a.owner().equals(b.owner());
        boolean moved = a.desc().equals(b.desc()) && related(a.owner(), b.owner());
        if (a.name().equals(b.name())) return a.name().matches("(method|field|comp)_\\d+") || a.owner().equals(b.owner()) || moved;
        return games.named(a.name()).equals(games.named(b.name())) && (a.owner().equals(b.owner()) || moved);
    }

    private boolean related(String a, String b) {
        return now.ancestors(a).contains(b) || now.ancestors(b).contains(a);
    }

    /** Whether a handler written for the old instruction can stand at the new one. */
    private boolean fits(MethodNode m, AnnotationNode a, AbstractInsnNode old, AbstractInsnNode is) {
        String kind = Mixins.simple(a);
        if (kind.equals("Inject") || kind.equals("ModifyVariable")) return true;
        MixinSelector x = ref(old), y = ref(is);
        Type before = old instanceof MethodInsnNode ? Type.getReturnType(x.desc()) : Type.getType(x.desc());
        Type after = is instanceof MethodInsnNode ? Type.getReturnType(y.desc()) : Type.getType(y.desc());
        if (kind.equals("ModifyExpressionValue")) return before.equals(after);
        if (old instanceof MethodInsnNode && kind.equals("ModifyArg") && MixinVerifier.shape(m, a, old).first() == 1) {
            Type t = Type.getArgumentTypes(m.desc)[0];
            Type[] args = Type.getArgumentTypes(y.desc()), had = Type.getArgumentTypes(x.desc());
            if (Verifier.value(a, "index") instanceof Integer i && i >= 0) return had.length == args.length && i < args.length && args[i].equals(t);
            return Arrays.stream(args).filter(t::equals).count() == 1;
        }
        List<Type> takes = MixinVerifier.operands(old), gives = MixinVerifier.operands(is);
        if (!before.equals(after) || takes == null || gives == null) return false;
        if (takes.equals(gives)) return true;
        // Called on a subclass now: the handler may keep its wider receiver type if it says so.
        boolean receiver = takes.size() == gives.size() && !takes.isEmpty() && takes.subList(1, takes.size()).equals(gives.subList(1, gives.size()))
                && old.getOpcode() != Opcodes.INVOKESTATIC && is.getOpcode() != Opcodes.INVOKESTATIC;
        if (!receiver || !now.ancestors(gives.get(0).getInternalName()).contains(takes.get(0).getInternalName())) return false;
        coerce(m);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void coerce(MethodNode m) {
        if (Mixins.coerced(m, 0)) return;
        int n = Type.getArgumentCount(m.desc);
        if (m.invisibleParameterAnnotations == null) m.invisibleParameterAnnotations = new List[n];
        m.invisibleAnnotableParameterCount = n;
        if (m.invisibleParameterAnnotations[0] == null) m.invisibleParameterAnnotations[0] = new ArrayList<>();
        m.invisibleParameterAnnotations[0].add(new AnnotationNode(Mixins.MIXIN + "injection/Coerce;"));
    }

    /**
     * The target's body was split up: the hooked instruction now sits in one new method that the target calls. Only for
     * hooks whose meaning does not depend on which of the two methods they run in.
     */
    private Pair extracted(MethodNode m, AnnotationNode a, List<Pair> pairs) {
        if (pairs.size() != 1 || Boolean.TRUE.equals(Verifier.value(a, "cancellable")) || Mixins.points(a).size() != 1
                || !Mixins.definitions(m).isEmpty() || Verifier.value(a, "locals") != null || Mixins.simple(a).equals("ModifyVariable")) return null;
        for (int i = 0; i < Type.getArgumentCount(m.desc); i++) if (Mixins.sugar(m, i)) return null;
        Pair p = pairs.get(0);
        AnnotationNode at = Mixins.points(a).get(0);
        MixinPoints.Found was = MixinPoints.find(p.old, at);
        // A constant is as definite as a member: it is followed to where all its uses went.
        if (was == null || was.count() == 0 || MixinPoints.target(at) == null && !MixinPoints.kind(at).equals("CONSTANT")) return null;
        Set<String> before = MixinGames.keys(games.before(p.type));
        List<MethodNode> with = games.now(p.type).methods.stream().filter(n -> {
            MixinPoints.Found f = MixinPoints.find(n, at);
            return f != null && f.all().size() == was.all().size() && !before.contains(n.name + n.desc);
        }).toList();
        if (with.size() != 1) return null;
        MethodNode to = with.get(0);
        int calls = 0;
        for (AbstractInsnNode i : p.to.instructions) {
            if (i instanceof MethodInsnNode x && x.owner.equals(p.type) && x.name.equals(to.name) && x.desc.equals(to.desc)) calls++;
        }
        // Code that moved into a static method is fine for a handler that never looks at the object.
        boolean intoStatic = (to.access & Opcodes.ACC_STATIC) != 0 && (p.old.access & Opcodes.ACC_STATIC) == 0
                && (m.access & Opcodes.ACC_STATIC) == 0 && !uses(m, 0);
        if (calls != 1 || staticDiffers(to, p.old) && !intoStatic) return null;
        MethodNode view = p.old;
        Type is = Type.getReturnType(to.desc);
        if (!is.equals(Type.getReturnType(view.desc))) {
            // An @Inject's callback depends on the method's return type, everything else only on the instruction.
            if (Mixins.simple(a).equals("Inject")) return null;
            view = new MethodNode(p.old.access, p.old.name, Type.getMethodDescriptor(is, Type.getArgumentTypes(p.old.desc)), null, null);
            p.old.instructions.accept(view);
            view.maxLocals = p.old.maxLocals;
            view.maxStack = p.old.maxStack;
        }
        return new Pair(p.type, view, to, p.args, "that code moved into a method of its own", null);
    }
}
