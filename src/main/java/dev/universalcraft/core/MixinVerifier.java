package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Checks one mixin class: its targets, shadows, accessors, injected methods, the instructions it hooks and the
 * parameters its handlers take.
 *
 * <p>Mixin itself only insists on the number of hooks in {@code require}, summed over all methods an injector lists.
 * That number usually comes from the config's {@code defaultRequire}, which is 0 unless set, so a lost hook is often
 * silent. This check is stricter on purpose: a hook that worked on the original version has to work on the target,
 * unless the author wrote {@code require = 0}. A selector that matched nothing on the original version either (mods
 * list alternatives for several versions) is not held against the mod.
 */
final class MixinVerifier {
    private static final String MIXIN = Mixins.MIXIN;

    private final Game target;
    /** Null when the version the mod was built for is unknown. */
    private final MixinGames games;
    /** NeoForge patches game code, so what is missing in the original game may still have worked there. */
    private final boolean neoforge;
    private final Report report;
    private final Universe now;

    MixinVerifier(Game target, Universe now, MixinGames games, boolean neoforge, Report report) {
        this.now = now;
        this.target = target;
        this.games = games;
        this.neoforge = neoforge;
        this.report = report;
    }

    /** Notes what a forced conversion leaves out; {@code m} is null for the whole mixin. */
    private void broken(ClassNode mixin, MethodNode m, ForcedMixins.Fix fix) {
        report.broken(mixin.name, m == null ? "" : m.name + m.desc, fix);
    }

    /** Whether something absent now was there before, so that its absence is this conversion's concern. */
    private boolean lost(boolean before) {
        return neoforge || games == null || before;
    }

    private ClassNode before(String t) {
        return games == null ? null : games.before(t);
    }

    void verify(ClassNode mixin) {
        if (Mixins.mixin(mixin) == null) return;
        List<ClassNode> targets = new ArrayList<>();
        boolean gone = false;
        for (String name : Mixins.targets(mixin)) {
            if (target != null && target.classes.containsKey(name)) {
                targets.add(target.node(name));
            } else if ((name.startsWith("net/minecraft/") || name.startsWith("com/mojang/blaze3d/")) && !Mixins.has(mixin, "Pseudo")
                    && lost(games != null && games.existed(name))) {
                report.blockers.add("mixin " + mixin.name + " targets missing class " + name);
                gone = true;
            } else if (name.startsWith("net/neoforged/") && !Mixins.has(mixin, "Pseudo") && !onlyAdds(mixin, name)) {
                report.blockers.add("mixin " + mixin.name + " targets the NeoForge class " + name);
                gone = true;
            } else if (name.startsWith(Rules.SHIMS) && !Mixins.has(mixin, "Pseudo")) {
                // A class rule may move an old game type to a shim that runs in its place. Check mixins against that
                // shim's real linkage shape: accessors and hooks are useful when the shim deliberately keeps that API.
                ClassNode shim = shim(name);
                if (shim == null) {
                    report.blockers.add("mixin " + mixin.name + " targets " + name + ", a missing UniversalCraft shim");
                    broken(mixin, null, ForcedMixins.Fix.MIXIN);
                    gone = true;
                } else targets.add(shim);
            }
        }
        if (targets.isEmpty() && gone) broken(mixin, null, ForcedMixins.Fix.MIXIN);
        if (targets.isEmpty()) return; // targets another mod; nothing to check against

        for (FieldNode f : mixin.fields) shadow(mixin, f, targets);
        for (MethodNode m : mixin.methods) method(mixin, m, targets);
    }

    private ClassNode shim(String name) {
        ClassInfo info = now.get(name);
        if (info == null) return null;
        ClassNode node = new ClassNode();
        node.name = info.name;
        node.access = info.access;
        node.superName = info.superName;
        node.interfaces = new ArrayList<>(info.interfaces);
        for (var field : info.fields.entrySet()) {
            int split = field.getKey().indexOf(':');
            node.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ASM9, field.getValue(),
                    field.getKey().substring(0, split), field.getKey().substring(split + 1), null, null));
        }
        for (var method : info.methods.entrySet()) {
            int split = method.getKey().indexOf('(');
            node.methods.add(new MethodNode(Opcodes.ASM9, method.getValue(), method.getKey().substring(0, split),
                    method.getKey().substring(split), null, null));
        }
        return node;
    }

    /**
     * Whether a mixin into a NeoForge class only adds to it: it hooks and overwrites nothing by annotation, and all it
     * shadows is in the class as it is provided here. Such a mixin can be left to apply.
     */
    private boolean onlyAdds(ClassNode mixin, String name) {
        if (now == null || now.get(name) == null) return false;
        for (FieldNode f : mixin.fields) {
            if (Verifier.find(Verifier.annotations(f), MIXIN + "Shadow;") != null && now.field(name, f.name + ":" + f.desc).member() == null) {
                return false;
            }
        }
        for (MethodNode m : mixin.methods) {
            for (AnnotationNode a : Verifier.annotations(m)) {
                if (Mixins.injector(a) || a.desc.equals(MIXIN + "Overwrite;") || a.desc.startsWith(MIXIN + "gen/")) return false;
                if (a.desc.equals(MIXIN + "Shadow;") && now.method(name, m.name + m.desc).member() == null) return false;
            }
        }
        return true;
    }

    // ---- shadows ----

    private static List<String> names(String own, AnnotationNode a) {
        List<String> out = new ArrayList<>();
        out.add(own);
        for (Object s : Verifier.list(Verifier.value(a, "aliases"))) out.add((String) s);
        return out;
    }

    static FieldNode field(ClassNode c, List<String> names, String desc) {
        return c == null ? null : c.fields.stream().filter(f -> names.contains(f.name) && f.desc.equals(desc)).findFirst().orElse(null);
    }

    static MethodNode method(ClassNode c, List<String> names, String desc) {
        return c == null ? null : c.methods.stream().filter(m -> names.contains(m.name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static boolean staticDiffers(int a, int b) {
        return ((a ^ b) & Opcodes.ACC_STATIC) != 0;
    }

    private void shadow(ClassNode mixin, FieldNode f, List<ClassNode> targets) {
        AnnotationNode a = Verifier.find(Verifier.annotations(f), MIXIN + "Shadow;");
        if (a == null) return;
        List<String> names = names(f.name, a);
        for (ClassNode t : targets) {
            FieldNode now = field(t, names, f.desc);
            if (now == null) {
                if (lost(field(before(t.name), names, f.desc) != null)) {
                    report.blockers.add("mixin " + mixin.name + " shadows missing field " + f.name + ":" + f.desc);
                    broken(mixin, null, ForcedMixins.Fix.MIXIN);
                }
            } else if (staticDiffers(now.access, f.access)) {
                report.blockers.add("mixin " + mixin.name + " shadows field " + f.name + ", which changed between static and instance");
                broken(mixin, null, ForcedMixins.Fix.MIXIN);
            }
        }
    }

    private void method(ClassNode mixin, MethodNode m, List<ClassNode> targets) {
        String where = "mixin " + mixin.name + "." + m.name;
        for (AnnotationNode a : Verifier.annotations(m)) {
            boolean overwrite = a.desc.equals(MIXIN + "Overwrite;");
            if (overwrite || a.desc.equals(MIXIN + "Shadow;")) {
                Object prefix = Verifier.value(a, "prefix");
                String p = prefix == null ? "shadow$" : (String) prefix;
                String name = !overwrite && m.name.startsWith(p) ? m.name.substring(p.length()) : m.name;
                List<String> names = names(name, a);
                for (ClassNode t : targets) {
                    MethodNode now = method(t, names, m.desc), old = method(before(t.name), names, m.desc);
                    if (now == null) {
                        if (lost(old != null)) {
                            report.blockers.add(where + " needs missing method " + name + m.desc);
                            broken(mixin, overwrite ? m : null, overwrite ? ForcedMixins.Fix.METHOD : ForcedMixins.Fix.MIXIN);
                        }
                    } else if (staticDiffers(now.access, m.access)) {
                        report.blockers.add(where + " needs a method that changed between static and instance");
                        broken(mixin, overwrite ? m : null, overwrite ? ForcedMixins.Fix.METHOD : ForcedMixins.Fix.MIXIN);
                    } else if (overwrite && old != null && !MixinGames.same(old, now)) {
                        report.warnings.add(where + " replaces a game method whose code has changed since the mod was built");
                    }
                }
            } else if (Mixins.accessor(a)) {
                for (ClassNode t : targets) accessor(mixin, m, a, t, where);
            } else if (Mixins.injector(a)) {
                for (ClassNode t : targets) injector(mixin, m, a, t, where);
            }
        }
    }

    private void accessor(ClassNode mixin, MethodNode m, AnnotationNode a, ClassNode t, String where) {
        String name = Mixins.accessed(m, a, List.of(t.name));
        if (name == null) return;
        String desc = Mixins.accessedDesc(m, a, name);
        if (a.desc.endsWith("/Invoker;")) {
            MethodNode now = MixinGames.method(t, name, desc);
            if (now == null) {
                if (lost(MixinGames.method(before(t.name), name, desc) != null)) {
                    report.blockers.add(where + " invokes missing method " + name + desc);
                    broken(mixin, m, ForcedMixins.Fix.METHOD);
                }
            } else if (!name.equals("<init>") && staticDiffers(now.access, m.access) && (now.access & Opcodes.ACC_STATIC) == 0) {
                report.blockers.add(where + " invokes a method that is no longer static");
                broken(mixin, m, ForcedMixins.Fix.METHOD);
            }
            return;
        }
        FieldNode now = field(t, List.of(name), desc), old = field(before(t.name), List.of(name), desc);
        if (now == null) {
            if (lost(old != null)) {
                report.blockers.add(where + " accesses missing field " + name + ":" + desc);
                broken(mixin, m, ForcedMixins.Fix.METHOD);
            }
        } else if (Type.getReturnType(m.desc) == Type.VOID_TYPE && (now.access & Opcodes.ACC_FINAL) != 0
                && old != null && (old.access & Opcodes.ACC_FINAL) == 0
                && Verifier.find(Verifier.annotations(m), MIXIN + "Mutable;") == null) {
            report.blockers.add(where + " sets field " + name + ", which is now final");
            broken(mixin, m, ForcedMixins.Fix.METHOD);
        }
    }

    // ---- injectors ----

    private void injector(ClassNode mixin, MethodNode m, AnnotationNode a, ClassNode t, String where) {
        Set<String> out = Verifier.value(a, "require") instanceof Integer r && r == 0 ? report.warnings : report.blockers;
        ClassNode was = before(t.name);
        boolean selected = false, anyOld = false, hit = false, looked = false;
        List<MethodNode> skipped = new ArrayList<>();
        List<String> missed = new ArrayList<>(), unmatched = new ArrayList<>();
        for (Object o : Verifier.list(Verifier.value(a, "method"))) {
            String raw = (String) o;
            if (MixinSelector.dynamic(raw)) {
                report.warnings.add(where + " uses a dynamic selector that cannot be checked: " + raw);
                return;
            }
            MixinSelector s = MixinSelector.parse(raw);
            if (s.owner() != null && !s.owner().equals(t.name)) continue;
            List<MethodNode> now = MixinGames.select(t, s), old = MixinGames.select(was, s);
            anyOld |= !old.isEmpty();
            if (now.isEmpty()) {
                // Mixin also searches methods that mixins, this one included, have already added to the target.
                if (!MixinGames.select(mixin, s.with(null, s.name(), s.desc())).isEmpty()) return;
                if (was != null && !old.isEmpty()) out.add(where + " injects into missing method " + raw);
                else missed.add(where + " injects into missing method " + raw);
                continue;
            }
            selected = true;
            for (MethodNode n : now) {
                MethodNode known = games == null ? null : games.successors.get(t.name + "." + n.name + n.desc);
                MethodNode o2 = known != null ? known : old.stream().filter(x -> x.name.equals(n.name) && x.desc.equals(n.desc)).findFirst()
                        .orElse(old.size() == 1 && now.size() == 1 ? old.get(0) : null);
                if (o2 != null && !neoforge && MixinGames.same(o2, n)) { // identical code: whatever worked still works
                    hit = looked = true;
                    continue;
                }
                if (o2 == null && was != null && !old.isEmpty()) { // an extra overload caught by a wildcard
                    skipped.add(n);
                    continue;
                }
                looked = true;
                hit |= points(mixin, m, a, t, n, o2, where, out, unmatched);
            }
        }
        // Every method found has new parameters: then one of them must still hold the hook, or the injection fails at load.
        if (!looked && !skipped.isEmpty()) {
            Set<String> none = new java.util.LinkedHashSet<>();
            for (MethodNode n : skipped) hit |= points(mixin, m, a, t, n, null, where, none, unmatched);
            if (!hit) out.addAll(none);
        }
        // On NeoForge the original may have differed from the game we compare with, but some method must match.
        if (!hit) out.addAll(unmatched);
        if (!selected || !hit) broken(mixin, m, ForcedMixins.Fix.OPTIONAL);
        // Alternatives for other versions may miss, but one of them has to hit.
        if (selected || anyOld) report.warnings.addAll(missed);
        else if (neoforge || games == null) out.addAll(missed);
        else report.warnings.addAll(missed);
    }

    /** @param unmatched receives hooks that match neither version */
    private boolean points(ClassNode mixin, MethodNode m, AnnotationNode a, ClassNode t, MethodNode now, MethodNode old, String where, Set<String> out,
                           List<String> unmatched) {
        AbstractInsnNode hook = null, place = null, oldPlace = null;
        boolean hit = false, unknown = false;
        List<AnnotationNode> all = Mixins.points(a);
        for (AnnotationNode at : all) {
            MixinPoints.Found n = MixinPoints.find(now, at), o = old == null ? null : MixinPoints.find(old, at);
            if (n == null) {
                unknown = true;
                expression(mixin, m, now, old, where, out);
                if (!MixinPoints.kind(at).equals("MIXINEXTRAS:EXPRESSION")) {
                    report.warnings.add(where + " hooks " + MixinPoints.kind(at) + " in a method that changed; this was not checked");
                }
                continue;
            }
            if (n.count() == 0) {
                String wanted = MixinPoints.target(at);
                String what = wanted != null ? wanted : MixinPoints.kind(at) + " in " + now.name;
                boolean never = o != null && o.count() == 0;
                if (never && !neoforge) continue;
                if (!never) broken(mixin, m, ForcedMixins.Fix.OPTIONAL);
                (never ? unmatched : out).add(where + (n.all().isEmpty() ? " hooks an instruction that is no longer there: "
                        : " hooks occurrence " + n.ordinal() + " of an instruction that now occurs less often: ") + what);
                continue;
            }
            if (o != null && o.count() > 0 && n.ordinal() >= 0 && n.all().size() != o.all().size()) {
                report.warnings.add(where + " hooks occurrence " + n.ordinal() + " of an instruction that now occurs "
                        + n.all().size() + " times instead of " + o.all().size());
            }
            hit = true;
            // A slice may select just one of several constructors. Only check direct, statically named targets.
            if (MixinPoints.kind(at).equals("NEW") && Mixins.simple(a).equals("WrapOperation")
                    && MixinPoints.target(at) != null && Verifier.list(Verifier.value(a, "slice")).isEmpty()
                    && Verifier.list(Verifier.value(a, "at")).contains(at)) {
                for (AbstractInsnNode allocation : n.chosen()) {
                    checkWrappedConstructor(mixin, m, a, (TypeInsnNode) allocation, where);
                }
            }
            if (hook == null) {
                hook = n.chosen().get(0);
                place = MixinPoints.place(hook, at);
                oldPlace = o == null || o.count() == 0 ? null : MixinPoints.place(o.chosen().get(0), at);
            }
        }
        if (hit || unknown || all.isEmpty()) signature(mixin, m, a, now, hook, where, out);
        if (games != null && games.relocated.contains(mixin.name + "." + m.name + m.desc)) {
            relocated(mixin, m, t, now, hook, where, out);
        } else if (place != null && oldPlace != null) {
            Set<String> captured = new java.util.LinkedHashSet<>();
            locals(m, a, t, now, place, old, oldPlace, where, captured);
            if (!captured.isEmpty()) broken(mixin, m, ForcedMixins.Fix.METHOD);
            out.addAll(captured);
        }
        return hit || unknown || all.isEmpty();
    }

    /**
     * A class-only NEW selector can still match after the constructor changes. MixinExtras checks every argument
     * before Operation, even for require=0. Reject just this handler before it can undo other mixins on the target.
     */
    private void checkWrappedConstructor(ClassNode mixin, MethodNode m, AnnotationNode a, TypeInsnNode allocation, String where) {
        String constructor = MixinPoints.constructor(allocation);
        if (constructor == null) return;
        Type[] arguments = Type.getArgumentTypes(constructor);
        Mixins.Shape handler = Mixins.shape(m, a, arguments.length);
        if (handler.first() == 0) return; // No recognizable Operation parameter.
        boolean matches = handler.first() - 1 == arguments.length;
        for (int i = 0; matches && i < arguments.length; i++) {
            matches = arguments[i].equals(handler.params()[i]) || Mixins.coerced(m, i);
        }
        if (!matches) {
            report.blockers.add(where + " wraps a constructor with different arguments: " + allocation.desc + ".<init>" + constructor);
            broken(mixin, m, ForcedMixins.Fix.METHOD);
        }
    }

    private void expression(ClassNode mixin, MethodNode m, MethodNode now, MethodNode old, String where, Set<String> out) {
        for (AnnotationNode d : Mixins.definitions(m)) {
            for (String key : List.of("method", "field")) {
                for (Object s : Verifier.list(Verifier.value(d, key))) {
                    MixinSelector sel = MixinSelector.parse((String) s);
                    if (!uses(now, sel) && (old == null || uses(old, sel))) {
                        out.add(where + " hooks an expression using something that is no longer there: " + s);
                        broken(mixin, m, ForcedMixins.Fix.OPTIONAL);
                    }
                }
            }
            report.warnings.add(where + " hooks an @Expression in a method that changed; only the names it uses were checked");
        }
    }

    static boolean uses(MethodNode m, MixinSelector s) {
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c && s.matches(c.owner, c.name, c.desc)) return true;
            if (i instanceof FieldInsnNode f && s.matches(f.owner, f.name, f.desc)) return true;
        }
        return false;
    }

    /** The values the hooked instruction consumes, which redirects and wrappers receive first; null if unknown. */
    static List<Type> operands(AbstractInsnNode i) {
        List<Type> out = new ArrayList<>();
        if (i instanceof MethodInsnNode c) {
            if (c.getOpcode() != Opcodes.INVOKESTATIC) out.add(Type.getObjectType(c.owner));
            out.addAll(List.of(Type.getArgumentTypes(c.desc)));
        } else if (i instanceof FieldInsnNode f) {
            if (f.getOpcode() == Opcodes.GETFIELD || f.getOpcode() == Opcodes.PUTFIELD) out.add(Type.getObjectType(f.owner));
            if (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC) out.add(Type.getType(f.desc));
        } else if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && MixinPoints.constructor(t) != null) {
            out.addAll(List.of(Type.getArgumentTypes(MixinPoints.constructor(t))));
        } else if (i.getOpcode() == Opcodes.INSTANCEOF) {
            out.addAll(List.of(Type.getObjectType("java/lang/Object"), Type.getObjectType("java/lang/Class")));
        } else {
            return null;
        }
        return out;
    }

    static Mixins.Shape shape(MethodNode m, AnnotationNode a, AbstractInsnNode hook) {
        List<Type> values = hook == null ? null : operands(hook);
        boolean array = Mixins.points(a).stream().anyMatch(at -> MixinPoints.argument(at, "array") != null);
        return Mixins.shape(m, a, values == null || array ? -1 : values.size() - (Mixins.simple(a).equals("ModifyArg")
                && !(hook instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESTATIC) ? 1 : 0));
    }

    /** An @Inject takes all of the target's arguments or none; every other injector may take the first few. */
    private void signature(ClassNode mixin, MethodNode m, AnnotationNode a, MethodNode now, AbstractInsnNode hook, String where, Set<String> out) {
        Mixins.Shape s = shape(m, a, hook);
        Type[] args = Type.getArgumentTypes(now.desc);
        String problem = null;
        if (Mixins.simple(a).equals("Inject")) {
            int ci = Mixins.callback(s.params());
            if (ci < 0) return;
            if (ci > 0 && ci != args.length) problem = "takes other arguments";
            if (Mixins.returnable(s.params()[ci]) == (Type.getReturnType(now.desc) == Type.VOID_TYPE)) problem = "returns something else";
        }
        for (int i = 0; problem == null && i < s.captured(); i++) {
            int p = s.first() + i;
            if (i >= args.length || !s.params()[p].equals(args[i]) && !Mixins.coerced(m, p)) problem = "takes other arguments";
        }
        if (problem == null && Mixins.simple(a).equals("ModifyReturnValue") && !Type.getReturnType(m.desc).equals(Type.getReturnType(now.desc))
                && !m.name.equals("<init>")) problem = "returns something else";
        if (problem != null) {
            out.add(where + " expects a different signature: " + now.name + now.desc + " " + problem);
            broken(mixin, m, ForcedMixins.Fix.METHOD);
        }
    }

    /** A handler whose captured locals MixinRetarget rearranged has to name what the new method declares, in order. */
    private void relocated(ClassNode mixin, MethodNode m, ClassNode t, MethodNode now, AbstractInsnNode hook, String where, Set<String> out) {
        Type[] params = Type.getArgumentTypes(m.desc);
        List<String> want = new ArrayList<>();
        for (int i = Mixins.callback(params) + 1; i < params.length && !Mixins.sugar(m, i); i++) {
            want.add(params[i].getSort() < Type.INT ? "I" : params[i].getDescriptor());
        }
        List<String> x = hook == null ? null : MixinLocals.at(t.name, now, hook);
        if (x == null || x.size() < want.size() || !x.subList(0, want.size()).equals(want)) {
            out.add(where + " captures local variables, which changed in " + now.name);
            broken(mixin, m, ForcedMixins.Fix.METHOD);
        }
    }

    private void locals(MethodNode m, AnnotationNode a, ClassNode t, MethodNode now, AbstractInsnNode hook,
                        MethodNode old, AbstractInsnNode oldHook, String where, Set<String> out) {
        Type[] params = Type.getArgumentTypes(m.desc);
        String lost = where + " captures local variables, which changed in " + now.name;
        if (Mixins.simple(a).equals("Inject") && Verifier.value(a, "locals") instanceof String[] mode && !mode[1].equals("NO_CAPTURE")) {
            int count = 0;
            for (int i = Mixins.callback(params) + 1; i < params.length && !Mixins.sugar(m, i); i++) count++;
            if (count > 0) {
                List<String> x = MixinLocals.at(t.name, now, hook), y = MixinLocals.at(t.name, old, oldHook);
                if (x == null || y == null || x.size() < count || y.size() < count || !x.subList(0, count).equals(y.subList(0, count))) out.add(lost);
            }
        }
        if (Mixins.simple(a).equals("ModifyVariable")) local(a, params[0], t, now, hook, old, oldHook, lost, out);
        for (int i = 0; i < params.length; i++) {
            AnnotationNode l = Verifier.find(Mixins.parameter(m, i), Mixins.EXTRAS + "sugar/Local;");
            if (l == null) continue;
            Type type = Verifier.value(l, "type") instanceof Type x ? x : params[i];
            if (type.getDescriptor().startsWith(Mixins.EXTRAS)) {
                report.warnings.add(where + " modifies a local variable of a method that changed; this was not checked");
            } else {
                local(l, type, t, now, hook, old, oldHook, lost, out);
            }
        }
    }

    private void local(AnnotationNode l, Type type, ClassNode t, MethodNode now, AbstractInsnNode hook,
                       MethodNode old, AbstractInsnNode oldHook, String lost, Set<String> out) {
        if (Boolean.TRUE.equals(Verifier.value(l, "argsOnly"))) {
            if (!now.desc.substring(0, now.desc.indexOf(')')).equals(old.desc.substring(0, old.desc.indexOf(')')))) out.add(lost);
            return;
        }
        List<String> x = MixinLocals.at(t.name, now, hook, false), y = MixinLocals.at(t.name, old, oldHook, false);
        if (x == null || y == null) {
            out.add(lost);
            return;
        }
        if (Verifier.value(l, "index") instanceof Integer i && i >= 0) {
            if (!x.equals(y)) out.add(lost);
            return;
        }
        String d = type.getSort() < Type.INT ? "I" : type.getDescriptor();
        long nowCount = x.stream().filter(d::equals).count(), oldCount = y.stream().filter(d::equals).count();
        if (nowCount != oldCount) out.add(lost);
    }
}
