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

/**
 * When an {@code implement OLD Shim} rule replaces a class's direct interface with a shim interface,
 * {@code OLD.super.method()} calls ({@code invokespecial OLD.method}) must target {@code Shim} so the JVM accepts
 * them as calls on a direct superinterface.
 */
class ImplementSuperCallTest {
    @Test
    void interfaceSuperCallFollowsImplementRule() throws Exception {
        String oldItf = "net/minecraft/class_827";
        String shimItf = "dev/universalcraft/shim/RenderOldBlockEntity";
        String otherItf = "net/minecraft/example/OtherItf";
        Rules rules = Rules.of("implement " + oldItf + " " + shimItf);

        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Impl", null, "java/lang/Object", new String[] {oldItf, otherItf});
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "run", "()I", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, oldItf, "fallback", "()I", true);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, otherItf, "keep", "()I", true);
        m.visitInsn(Opcodes.IADD);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();

        byte[] out = rules.classes(w.toByteArray(), Map.of());
        ClassNode n = new ClassNode();
        new ClassReader(out).accept(n, 0);

        assertEquals(List.of(shimItf, otherItf), n.interfaces);
        List<String> calls = new ArrayList<>();
        for (MethodNode mn : n.methods) {
            for (AbstractInsnNode i : mn.instructions) {
                if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + (c.itf ? ":itf" : ""));
            }
        }
        assertEquals(List.of(shimItf + ".fallback:itf", otherItf + ".keep:itf"), calls);
    }
}
