package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_FINAL;
import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ACC_PRIVATE;
import static org.objectweb.asm.Opcodes.ACC_PROTECTED;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ACC_STATIC;

/**
 * Checks that a mod, already under the target's runtime names, links against the target game: every referenced class
 * and member exists with a compatible shape, overrides still override something, and mixins still find their targets.
 */
final class Verifier {
    private final Game target;
    private final Universe now;
    /** The same mod against the version it was built for, or null if that version is unknown. */
    private final Universe before;
    private final Rules rules;
    private final boolean neoforge;
    private final boolean checkFabricApi;
    private final Report report;
    private MixinGames games;
    private final Set<String> added = new HashSet<>();

    Verifier(Game target, Universe now, Universe before, Rules rules, boolean neoforge, boolean checkFabricApi, Report report) {
        this.target = target;
        this.now = now;
        this.before = before;
        this.rules = rules;
        this.neoforge = neoforge;
        this.checkFabricApi = checkFabricApi;
        this.report = report;
    }

    /** Supplies the original game's bytecode, so that mixin hooks can be compared before and after. */
    Verifier games(MixinGames games) {
        this.games = games;
        return this;
    }

    /** @param refmaps mixin class name to its refmap entries, for every class listed in a mixin config */
    void verify(Iterable<byte[]> classes, Map<String, Map<String, String>> refmaps) {
        for (byte[] bytes : classes) {
            if (!refmaps.containsKey(new ClassReader(bytes).getClassName())) continue;
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
            Mixins.added(node, now, added);
        }
        for (byte[] bytes : classes) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
            Map<String, String> refmap = refmaps.get(node.name);
            types(node);
            members(node);
            if (refmap != null) new MixinVerifier(target, now, games, neoforge, report).verify(node);
            else inheritance(node);
        }
        // A class the JVM refuses stops the game, however well it links (tinkers23).
        for (String fault : new BytecodeCheck(now).check(classes)) report.blockers.add("bytecode the game would refuse: " + fault);
    }

    private boolean isGame(String c) {
        return c.startsWith("net/minecraft/") || target.classes.containsKey(c)
                || before != null && c.startsWith("com/mojang/") && before.get(c) != null && now.get(c) == null;
    }

    static boolean isGameName(String c) {
        return c.startsWith("net/minecraft/") || c.startsWith("com/mojang/");
    }

    /** Classes whose absence is a definite failure rather than an optional integration with another mod. */
    private boolean mustExist(String c) {
        return isGame(c) || c.startsWith("net/neoforged/") || c.startsWith("net/minecraftforge/")
                || checkFabricApi && c.startsWith("net/fabricmc/fabric/");
    }

    private void types(ClassNode node) {
        Set<String> seen = new HashSet<>();
        node.accept(new ClassRemapper(new ClassNode(), new Remapper() {
            @Override
            public String map(String name) {
                seen.add(name);
                return null;
            }
        }));
        for (String c : seen) {
            if (now.get(c) != null) continue;
            // Fabric jars may carry classes for other loaders. If a class was already missing on the original
            // version, the code using it was never reachable there and is not this conversion's concern.
            boolean dead = !neoforge && before != null && before.get(c) == null && !c.startsWith("net/fabricmc/fabric/");
            if (dead) continue;
            if (mustExist(c)) report.blockers.add("missing class " + c + " (used by " + node.name + ")");
            else if (c.startsWith("net/fabricmc/fabric/")) {
                report.warnings.add("uses Fabric API, which was not supplied, so those calls were not checked");
            }
        }
    }

    /** Whether the member being checked is called with super. */
    private boolean superCall;

    private void members(ClassNode node) {
        for (MethodNode m : node.methods) {
            String where = node.name + "." + m.name;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode i) {
                    // A super call may reach a method that became protected: the caller is a subclass, which the JVM allows.
                    superCall = i.getOpcode() == Opcodes.INVOKESPECIAL && !i.name.equals("<init>");
                    method(i.owner, i.name + i.desc, i.itf, i.getOpcode() == Opcodes.INVOKESTATIC, where);
                    superCall = false;
                } else if (insn instanceof FieldInsnNode i) {
                    boolean isStatic = i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.PUTSTATIC;
                    field(i.owner, i.name + ":" + i.desc, isStatic, where);
                } else if (insn instanceof InvokeDynamicInsnNode i) {
                    lambda(i, where);
                    for (Object arg : i.bsmArgs) {
                        if (!(arg instanceof Handle h)) continue;
                        if (h.getTag() <= Opcodes.H_PUTSTATIC) {
                            field(h.getOwner(), h.getName() + ":" + h.getDesc(),
                                    h.getTag() == Opcodes.H_GETSTATIC || h.getTag() == Opcodes.H_PUTSTATIC, where);
                        } else {
                            method(h.getOwner(), h.getName() + h.getDesc(), h.isInterface(),
                                    h.getTag() == Opcodes.H_INVOKESTATIC, where);
                        }
                    }
                }
            }
        }
    }

    /**
     * screens33: a lambda whose interface no longer has that abstract method is made without complaint and throws
     * AbstractMethodError when used.
     */
    private void lambda(InvokeDynamicInsnNode indy, String where) {
        if (!indy.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory") || !(indy.bsmArgs[0] instanceof Type sam)) return;
        String itf = Type.getReturnType(indy.desc).getInternalName();
        if (now.get(itf) == null || !mustExist(itf) && !itf.startsWith("dev/universalcraft/")) return;
        if (!neoforge && (itf.startsWith("net/neoforged/") || itf.startsWith("net/minecraftforge/"))) return;
        String key = indy.name + sam.getDescriptor();
        Universe.Found found = now.method(itf, key);
        if (found.member() != null ? found.member().is(ACC_ABSTRACT) : !found.complete()) return;
        report.blockers.add("lambda for " + itf + " which has no abstract method " + key + " (used by " + where + ")");
    }

    private void method(String owner, String key, boolean itf, boolean isStatic, String where) {
        if (owner.startsWith("[") || now.get(owner) == null) return;
        if (mustExist(owner) && now.get(owner).isInterface() != itf) {
            report.blockers.add(owner + " changed between class and interface (used by " + where + ")");
            return;
        }
        member(owner, key, now.method(owner, key), before == null ? null : before.method(owner, key), isStatic, where);
    }

    private void field(String owner, String key, boolean isStatic, String where) {
        if (now.get(owner) == null) return;
        member(owner, key, now.field(owner, key), before == null ? null : before.field(owner, key), isStatic, where);
    }

    /**
     * tinkers25: members that link against 26.4 as before but hold something else, because only a type argument changed:
     * the code would fail where it uses the value. Each is reported until it is translated.
     */
    private static final Map<String, String> CHANGED_MEANING = Map.of(
            "net/minecraft/world/level/storage/loot/LootPool$Builder.conditions", "holds Holder<LootItemCondition> entries now",
            "net/minecraft/world/level/storage/loot/LootPool$Builder.functions", "holds Holder<LootItemFunction> entries now",
            "net/minecraft/world/level/storage/loot/LootTable$Builder.functions", "holds Holder<LootItemFunction> entries now",
            "net/minecraft/world/level/storage/loot/functions/SetEnchantmentsFunction.enchantments", "maps to Holder<ContextIntProvider>, not NumberProvider, now",
            "net/minecraft/world/level/levelgen/feature/rootplacers/RootPlacer.rootPlacerParts", "groups holder codecs now",
            "net/minecraft/world/item/enchantment/ConditionalEffect.requirements", "is an Optional<Holder<LootItemCondition>> now");

    private static final String NEW_PROVIDERS = "net/minecraft/world/level/storage/loot/providers/number/ints/ContextIntProvider";

    private void changedMeaning(String owner, String key, String where) {
        int end = key.indexOf('(') >= 0 ? key.indexOf('(') : key.indexOf(':');
        String why = end < 0 ? null : CHANGED_MEANING.get(owner + "." + key.substring(0, end));
        if (why != null && now.get(NEW_PROVIDERS) != null && before != null && before.get(NEW_PROVIDERS) == null) {
            report.blockers.add(owner + "." + key.substring(0, end) + " " + why + " (used by " + where + ")");
        }
    }

    private void member(String owner, String key, Universe.Found found, Universe.Found old, boolean isStatic, String where) {
        // The other loaders' half of a Fabric jar for several loaders never runs, but may meet our API layer.
        if (!neoforge && (owner.startsWith("net/neoforged/") || owner.startsWith("net/minecraftforge/"))) return;
        String id = owner + "." + key;
        if (found.member() == null) {
            // UniversalCraft's own shims stand in for game classes: a member they lack is as missing as the game's.
            boolean ours = owner.startsWith("dev/universalcraft/");
            // tinkers25: a game class with a library parent (FriendlyByteBuf extends netty's ByteBuf) is never complete;
            // a method Forge added to it is missing all the same.
            boolean extension = neoforge && ForgeAdapter.extension(now.ancestors(owner), key)
                    || old != null && old.member() != null; // or the older game's class had it itself
            if (!found.complete() && !extension || !ours && now.ancestors(owner).stream().noneMatch(this::mustExist)) return;
            if (now.ancestors(owner).stream().anyMatch(a -> added.contains(a + "." + key))) return; // by one of the mod's own mixins
            if (now.ancestors(owner).stream().anyMatch(a -> rules.hook(a, key))) return; // by one of UniversalCraft's mixins
            boolean existedBefore = old != null && old.member() != null;
            boolean intermediary = key.matches("(method|field|comp)_\\d+.*");
            boolean fabricApi = owner.startsWith("net/fabricmc/fabric/");
            if (neoforge || existedBefore || fabricApi || ours || before == null && intermediary) {
                report.blockers.add("missing member " + id + " (used by " + where + ")");
            } else if (isGame(owner)) {
                report.warnings.add("unverified member " + id + ", probably added by another mod (used by " + where + ")");
            }
            return;
        }
        Universe.Member m = found.member();
        if (!mustExist(m.owner().name)) return;
        changedMeaning(m.owner().name, key, where);
        if (m.is(ACC_STATIC) != isStatic) {
            report.blockers.add(id + " changed between static and instance (used by " + where + ")");
        }
        if (old != null && old.member() != null && visibility(m.access()) < visibility(old.member().access())
                && !(superCall && m.is(Opcodes.ACC_PROTECTED))) {
            report.blockers.add(id + " is less visible than before (used by " + where + ")");
        }
    }

    private static int visibility(int access) {
        if ((access & ACC_PUBLIC) != 0) return 3;
        if ((access & ACC_PROTECTED) != 0) return 2;
        return (access & ACC_PRIVATE) != 0 ? 0 : 1;
    }

    private void inheritance(ClassNode node) {
        List<String> ancestors = now.ancestors(node.name);
        if (ancestors.stream().skip(1).noneMatch(this::isGame)) return;

        ClassInfo sup = node.superName == null ? null : now.get(node.superName);
        if (sup != null && isGame(sup.name)) {
            ClassInfo oldSup = before == null ? null : before.get(sup.name);
            if ((sup.access & ACC_FINAL) != 0 && (oldSup == null || (oldSup.access & ACC_FINAL) == 0)) {
                report.blockers.add(node.name + " extends " + sup.name + ", which is now final");
            }
            if (sup.isInterface()) report.blockers.add(sup.name + " became an interface (extended by " + node.name + ")");
        }
        for (String i : node.interfaces) {
            ClassInfo info = now.get(i);
            if (info != null && isGame(i) && !info.isInterface()) report.blockers.add(i + " is no longer an interface (implemented by " + node.name + ")");
        }

        List<String> above = new ArrayList<>(node.interfaces);
        if (node.superName != null) above.add(node.superName);
        for (String a : above) {
            ClassInfo info = now.get(a);
            if (info == null || !isGame(a) || info.permitted.isEmpty() || info.permitted.contains(node.name)) continue;
            ClassInfo old = before == null ? null : before.get(a);
            if (old == null || old.permitted.isEmpty()) report.blockers.add(node.name + " extends " + a + ", which is now sealed");
        }

        for (MethodNode m : node.methods) {
            if (m.name.startsWith("<") || (m.access & (ACC_STATIC | ACC_PRIVATE)) != 0) continue;
            String key = m.name + m.desc;
            Universe.Found over = now.inherited(node.name, key);
            Universe.Found was = before == null ? null : before.inherited(node.name, key);
            if (over.missing() && !rules.forwards(node.name, key, now)) {
                boolean overrodeGame = was != null && was.member() != null && isGame(was.member().owner().name);
                if (overrodeGame && Uncalled.onlyByTheMod(was.member().owner().name, key, before.ancestors(node.name))) continue;
                if (overrodeGame || before == null && m.name.startsWith("method_")) {
                    report.blockers.add("override no longer called: " + node.name + "." + key);
                }
            } else if (over.member() != null && over.member().is(ACC_FINAL) && isGame(over.member().owner().name)
                    && (was == null || was.member() == null || !was.member().is(ACC_FINAL))) {
                report.blockers.add(node.name + "." + key + " overrides a method that is now final");
            }
        }

        if ((node.access & (ACC_ABSTRACT | ACC_INTERFACE)) != 0) return;
        for (String a : ancestors) {
            ClassInfo info = now.get(a);
            if (info == null) continue;
            for (var e : info.methods.entrySet()) {
                if ((e.getValue() & ACC_ABSTRACT) == 0) continue;
                Universe.Found impl = now.method(node.name, e.getKey());
                if (!impl.complete() || impl.member() == null || !impl.member().is(ACC_ABSTRACT)) continue;
                // If it was already unimplemented against the original version, another mod supplies it at runtime.
                if (!neoforge && before != null) {
                    Universe.Found was = before.method(node.name, e.getKey());
                    if (was.member() != null && was.member().is(ACC_ABSTRACT)) continue;
                }
                report.blockers.add(node.name + " does not implement " + a + "." + e.getKey());
            }
        }
    }

    // ---- annotation helpers shared with MixinVerifier ----

    static List<AnnotationNode> annotations(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        List<AnnotationNode> out = new ArrayList<>();
        if (visible != null) out.addAll(visible);
        if (invisible != null) out.addAll(invisible);
        return out;
    }

    static AnnotationNode find(List<AnnotationNode> list, String desc) {
        return list.stream().filter(a -> a.desc.equals(desc)).findFirst().orElse(null);
    }

    static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i < a.values.size(); i += 2) {
            if (a.values.get(i).equals(key)) return a.values.get(i + 1);
        }
        return null;
    }

    static List<?> list(Object value) {
        return value == null ? List.of() : value instanceof List<?> l ? l : List.of(value);
    }

    static List<AnnotationNode> annotations(MethodNode m) {
        return annotations(m.visibleAnnotations, m.invisibleAnnotations);
    }

    static List<AnnotationNode> annotations(FieldNode f) {
        return annotations(f.visibleAnnotations, f.invisibleAnnotations);
    }

    static boolean isNew(AbstractInsnNode insn, String type) {
        return insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(type);
    }
}
