package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Old mods make a DimensionArgument with new; 26.4 has a private constructor and one canonical instance. */
class DimensionArgumentRuleTest {
    private static final String DIMENSION = "net/minecraft/commands/arguments/DimensionArgument";

    @Test
    void oldDimensionConstructorBecomesTheCanonicalSingleton() throws Exception {
        ClassWriter dim = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        dim.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, DIMENSION, null, "java/lang/Object", null);
        MethodVisitor ctor = dim.visitMethod(Opcodes.ACC_PRIVATE, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(0, 0);
        ctor.visitEnd();
        dim.visitEnd();

        ClassWriter mod = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        mod.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Command", null, "java/lang/Object", null);
        MethodVisitor m = mod.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register", "()Ljava/lang/Object;", null, null);
        m.visitCode();
        m.visitTypeInsn(Opcodes.NEW, DIMENSION);
        m.visitInsn(Opcodes.DUP);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, DIMENSION, "<init>", "()V", false);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        mod.visitEnd();

        ClassInfo target = ClassInfo.read(dim.toByteArray());
        ClassInfo info = ClassInfo.read(mod.toByteArray());
        Rules rules = Rules.of(java.nio.file.Files.readAllLines(java.nio.file.Path.of("src/main/resources/universalcraft/rules/mantle27-26.rules")).stream().map(s -> s.replaceAll("(^|\s)#.*", "").strip()).filter(s -> !s.isEmpty() && s.contains("DimensionArgument")).toArray(String[]::new));
        rules.source("1.21.1", false);
        ClassNode n = new ClassNode();
        new ClassReader(rules.members(mod.toByteArray(), new Universe(List.of(Map.of(target.name, target, info.name, info))))).accept(n, 0);

        List<String> calls = new ArrayList<>();
        for (MethodNode x : n.methods) {
            for (AbstractInsnNode i : x.instructions) {
                if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name);
            }
        }
        assertEquals(List.of("dev/universalcraft/shim/M27Arguments.dimension"), calls);
    }
}
