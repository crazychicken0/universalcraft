package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Class rules with a version prefix, which rename a class the target still has under another meaning. */
class ModelsRulesTest {
    private static final String OLD = "net/minecraft/class_1087", SHIM = "dev/universalcraft/shim/ModelsBakedModel";

    /** A mod class implementing OLD whose method calls OLD.method_4710 on itself. */
    private static byte[] modModel() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Model", null, "java/lang/Object", new String[] {OLD});
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "overrides", "()Ljava/lang/Object;", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, OLD, "method_4710", "()Ljava/lang/Object;", true);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 1);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n;
    }

    private static String owner(ClassNode n) {
        for (MethodNode m : n.methods) for (var i : m.instructions) if (i instanceof MethodInsnNode c) return c.owner;
        throw new AssertionError();
    }

    /** The target has a class of the old name; only the prefixed rule renames it, and only for older mods. */
    @Test
    void aPrefixedClassRuleRenamesAClassTheTargetStillHas() {
        Map<String, ClassInfo> target = Map.of(OLD, new ClassInfo(OLD, Opcodes.ACC_INTERFACE | Opcodes.ACC_PUBLIC, null, java.util.List.of()));
        Rules plain = Rules.of("class " + OLD + " " + SHIM);
        plain.source("1.20.1");
        assertEquals(OLD, node(plain.classes(modModel(), target)).interfaces.get(0), "a plain class rule waits for the class to go");

        Rules rules = Rules.of("<1.21.2 class " + OLD + " " + SHIM);
        rules.source("1.21.4");
        assertEquals(OLD, node(rules.classes(modModel(), target)).interfaces.get(0), "mods made after the change keep the class");
        rules.source("1.20.1");
        ClassNode n = node(rules.classes(modModel(), target));
        assertEquals(SHIM, n.interfaces.get(0));
        assertEquals(SHIM, owner(n), "member uses follow the class");
        assertTrue(rules.used.contains("class " + OLD));
        assertEquals(SHIM, rules.after(new org.objectweb.asm.commons.Remapper() { }, target).map(OLD), "mixin targets follow too");
        assertEquals(SHIM, rules.renamed(target, target).keySet().iterator().next(), "and so does the original game");
    }
}
