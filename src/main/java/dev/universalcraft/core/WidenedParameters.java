package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Repoints calls to game methods that only accept a broader type now, such as {@code Vec3(Vector3f)}, which takes any
 * {@code Vector3fc}. The values on the stack are the same, so only the descriptor of the call changes. A call is left
 * alone unless exactly one method of that name and shape accepts everything it passes.
 */
final class WidenedParameters {
    private WidenedParameters() { }

    static int adapt(Map<String, byte[]> classes, Universe game) {
        int repointed = 0;
        for (var entry : classes.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = new ClassNode();
            new ClassReader(entry.getValue()).accept(node, 0);
            int before = repointed;
            for (MethodNode method : node.methods) {
                for (var insn : method.instructions) {
                    if (!(insn instanceof MethodInsnNode call) || !gameClass(call.owner)) continue;
                    String wider = wider(call, game);
                    if (wider != null) {
                        call.desc = wider;
                        repointed++;
                    }
                }
            }
            if (repointed > before) {
                // Only descriptors changed: frames and stack sizes stay as they are.
                ClassWriter writer = new ClassWriter(0);
                node.accept(writer);
                entry.setValue(writer.toByteArray());
            }
        }
        return repointed;
    }

    private static boolean gameClass(String name) {
        return name.startsWith("net/minecraft/") || name.startsWith("com/mojang/");
    }

    private static String wider(MethodInsnNode call, Universe game) {
        if (game.get(call.owner) == null || game.method(call.owner, call.name + call.desc).member() != null) return null;
        Type[] passed = Type.getArgumentTypes(call.desc);
        Type returned = Type.getReturnType(call.desc);
        // A constructor is the class's own; any other method may be inherited.
        Iterable<String> owners = call.name.equals("<init>") ? java.util.List.of(call.owner) : game.ancestors(call.owner);
        Set<String> candidates = new LinkedHashSet<>();
        for (String owner : owners) {
            ClassInfo info = game.get(owner);
            if (info == null) continue;
            for (String key : info.methods.keySet()) {
                if (!key.startsWith(call.name + "(")) continue;
                String desc = key.substring(call.name.length());
                if (Type.getReturnType(desc).equals(returned) && accepts(Type.getArgumentTypes(desc), passed, game)) candidates.add(desc);
            }
        }
        return candidates.size() == 1 ? candidates.iterator().next() : null;
    }

    private static boolean accepts(Type[] wanted, Type[] passed, Universe game) {
        if (wanted.length != passed.length) return false;
        for (int i = 0; i < wanted.length; i++) {
            if (wanted[i].equals(passed[i])) continue;
            if (wanted[i].getSort() != Type.OBJECT || passed[i].getSort() != Type.OBJECT) return false;
            String to = wanted[i].getInternalName(), from = passed[i].getInternalName();
            // Object would accept anything, which says nothing about the method meaning the same.
            if (to.equals("java/lang/Object")) return false;
            // JOML is not among the game's classes: its read-only interfaces are named after the class, with a c.
            boolean readOnly = from.startsWith("org/joml/") && to.equals(from + "c");
            if (!readOnly && !game.ancestors(from).contains(to)) return false;
        }
        return true;
    }
}
