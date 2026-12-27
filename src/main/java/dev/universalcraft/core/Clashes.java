package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds a mod's own members that would collide with the game once the game uses readable names. Under intermediary
 * names a mod class could extend Screen and add its own {@code init()}; when Screen's method_25426 becomes
 * {@code init()}, the mod's method would silently override it. Such members get a new name before translation.
 */
final class Clashes {
    private static final String PREFIX = "uc$";
    /** Item.isCorrectToolForDrops(ItemStack, BlockState): Forge's then, the game's own since 1.20.5. */
    private static final Set<String> ADOPTED = Set.of("isCorrectToolForDrops(Lnet/minecraft/class_1799;Lnet/minecraft/class_2680;)Z");
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";

    private final Universe old;
    private final Map<String, ClassInfo> own;
    private final Universe target;
    private final Remapper bridge;
    /** Mixin class to the game classes its members are merged into. */
    private final Map<String, List<String>> mixins = new HashMap<>();
    private final Set<String> shadows = new HashSet<>();
    final Names renames = new Names();

    /**
     * @param own    the mod's classes, not yet bridged
     * @param old    the mod with the game it was built for
     * @param target the game it is going to
     */
    Clashes(Map<String, ClassInfo> own, Iterable<byte[]> classes, Universe old, Universe target, Remapper bridge) {
        this.own = own;
        this.old = old;
        this.target = target;
        this.bridge = bridge;
        for (byte[] c : classes) mixin(c);
        for (String c : own.keySet()) fields(c);
        methods();
    }

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder();
        for (var table : List.of(renames.methods, renames.fields)) table.forEach((owner, m) -> m.keySet().forEach(k -> s.append(s.isEmpty() ? "" : ", ").append(owner).append('.').append(k)));
        return s.toString();
    }

    int count() {
        return renames.methods.values().stream().mapToInt(Map::size).sum() + renames.fields.values().stream().mapToInt(Map::size).sum();
    }

    /** Applies the new names. An accessor's target is implied by its name, so it is spelled out first. */
    byte[] apply(byte[] bytes) {
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        Map<String, String> mine = renames.methods.getOrDefault(node.name, Map.of());
        for (MethodNode m : node.methods) {
            if (!mine.containsKey(m.name + m.desc)) continue;
            for (AnnotationNode a : Verifier.annotations(m)) {
                if (!a.desc.equals(MIXIN + "gen/Accessor;") && !a.desc.equals(MIXIN + "gen/Invoker;")) continue;
                Object value = Verifier.value(a, "value");
                String implied = Mixins.accessed(m, a, Mixins.targets(node));
                if (value != null && !value.equals("") || implied == null) continue;
                if (a.values == null) a.values = new ArrayList<>();
                a.values.add("value");
                a.values.add(implied);
            }
        }
        var w = new org.objectweb.asm.ClassWriter(0);
        node.accept(new org.objectweb.asm.commons.ClassRemapper(w, renames.remapper(old::get)));
        return w.toByteArray();
    }

    private void mixin(byte[] bytes) {
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, org.objectweb.asm.ClassReader.SKIP_CODE);
        AnnotationNode ann = Verifier.find(Verifier.annotations(node.visibleAnnotations, node.invisibleAnnotations), MIXIN + "Mixin;");
        if (ann == null) return;
        List<String> targets = new ArrayList<>();
        for (Object t : Verifier.list(Verifier.value(ann, "value"))) targets.add(((Type) t).getInternalName());
        for (Object t : Verifier.list(Verifier.value(ann, "targets"))) targets.add(((String) t).replace('.', '/'));
        mixins.put(node.name, targets);
        for (MethodNode m : node.methods) {
            if (Verifier.annotations(m).stream().anyMatch(a -> a.desc.equals(MIXIN + "Shadow;") || a.desc.equals(MIXIN + "Overwrite;"))) {
                shadows.add(node.name + "." + m.name + m.desc);
            }
        }
        for (var f : node.fields) {
            if (Verifier.find(Verifier.annotations(f), MIXIN + "Shadow;") != null) shadows.add(node.name + "." + f.name + ":" + f.desc);
        }
    }

    /** Whether some game class above {@code owner} has the member, under its new name, now or in the old version. */
    private boolean gameHas(String owner, String key, boolean method) {
        List<String> above = new ArrayList<>(old.ancestors(owner));
        List<String> merged = mixins.getOrDefault(owner, List.of());
        for (String t : merged) above.addAll(old.ancestors(t));
        String wanted = translate(owner, key, method);
        for (String a : above) {
            if (own.containsKey(a) || !Verifier.isGameName(a)) continue;
            // Private members of a superclass are invisible, but a mixin shares its target's privates.
            boolean all = merged.contains(a);
            ClassInfo before = old.get(a);
            if (before != null) {
                for (var e : (method ? before.methods : before.fields).entrySet()) {
                    if ((all || (e.getValue() & Opcodes.ACC_PRIVATE) == 0) && translate(a, e.getKey(), method).equals(wanted)) return true;
                }
            }
            for (String t : target.ancestors(bridge.map(a))) {
                ClassInfo now = target.get(t);
                if (now == null || !Verifier.isGameName(t)) continue;
                Integer acc = (method ? now.methods : now.fields).get(wanted);
                if (acc != null && (all || (acc & Opcodes.ACC_PRIVATE) == 0)) return true;
            }
        }
        return false;
    }

    /** Whether the two already shared the name in the version the mod was built for, so that nothing changes. */
    private boolean already(String owner, String key, boolean method) {
        for (String t : mixins.getOrDefault(owner, List.of())) {
            if ((method ? old.method(t, key) : old.field(t, key)).member() != null) return true;
        }
        if (method) return false; // left to the caller, which looks at overriding
        ClassInfo c = old.get(owner);
        return c != null && c.superName != null && old.field(c.superName, key).member() != null;
    }

    private String translate(String owner, String key, boolean method) {
        int i = key.indexOf(method ? '(' : ':');
        return method ? bridge.mapMethodName(owner, key.substring(0, i), key.substring(i)) + bridge.mapMethodDesc(key.substring(i))
                : bridge.mapFieldName(owner, key.substring(0, i), key.substring(i + 1)) + ":" + bridge.mapDesc(key.substring(i + 1));
    }

    private boolean candidate(String owner, String key) {
        return !key.startsWith("<") && !key.substring(0, key.indexOf(key.indexOf('(') < 0 ? ':' : '(')).contains("$")
                && !key.matches("(method|field|comp)_\\d+\\W.*") && !shadows.contains(owner + "." + key);
    }

    private void fields(String c) {
        for (String key : own.get(c).fields.keySet()) {
            if (candidate(c, key) && !already(c, key, false) && gameHas(c, key, false)) renames.field(c, key, PREFIX + key.substring(0, key.indexOf(':')));
        }
    }

    private void methods() {
        // Methods that override or implement one another inside the mod must be renamed together.
        Map<String, String> parent = new HashMap<>();
        Set<String> clashing = new HashSet<>(), intended = new HashSet<>();
        for (String c : own.keySet()) {
            List<String> mine = old.ancestors(c).stream().filter(own::containsKey).toList();
            Map<String, String> first = new HashMap<>();
            for (String a : mine) {
                for (String key : own.get(a).methods.keySet()) {
                    if (!candidate(a, key) || key.startsWith("values()") || key.startsWith("valueOf(")) continue;
                    String member = a + " " + key;
                    String other = first.putIfAbsent(key, member);
                    if (other != null) parent.put(root(parent, member), root(parent, other));
                }
            }
            first.forEach((key, member) -> {
                if (gameHas(c, key, true)) clashing.add(member);
                // A Forge method the game has since taken as its own (a name rule carries it over): the override is meant.
                if (ADOPTED.contains(key)) {
                    intended.add(member);
                    return;
                }
                if (already(c, key, true)) {
                    intended.add(member);
                    return;
                }
                Universe.Found over = old.inherited(c, key);
                // Not only the game: overriding a library method, or an ancestor nobody can see, is deliberate too.
                if (over.missing() || over.member() != null && own.containsKey(over.member().owner().name)) return;
                intended.add(member);
            });
        }
        Set<String> skip = new HashSet<>(), hit = new HashSet<>();
        intended.forEach(m -> skip.add(root(parent, m)));
        clashing.forEach(m -> hit.add(root(parent, m)));
        hit.removeAll(skip);
        own.forEach((c, info) -> {
            for (String key : info.methods.keySet()) {
                if (candidate(c, key) && hit.contains(root(parent, c + " " + key))) {
                    renames.method(c, key, PREFIX + key.substring(0, key.indexOf('(')));
                }
            }
        });
    }

    private static String root(Map<String, String> parent, String x) {
        String r = x;
        for (String p; (p = parent.get(r)) != null && !p.equals(r); ) r = p;
        return r;
    }
}
