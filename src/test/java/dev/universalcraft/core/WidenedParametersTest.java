package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WidenedParametersTest {
    private static final String VEC = "net/minecraft/world/phys/Vec3";

    @Test
    void repointsACallWhoseParameterIsBroaderNow() {
        ClassInfo vec = new ClassInfo(VEC, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        vec.methods.put("<init>(Lorg/joml/Vector3fc;)V", Opcodes.ACC_PUBLIC);
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/Use.class", use("(Lorg/joml/Vector3f;)V"));

        assertEquals(1, WidenedParameters.adapt(classes, new Universe(List.of(Map.of(VEC, vec)))));
        assertEquals("(Lorg/joml/Vector3fc;)V", call(classes.get("example/Use.class")).desc);
    }

    @Test
    void leavesACallThatNoMethodAccepts() {
        ClassInfo vec = new ClassInfo(VEC, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        vec.methods.put("<init>(Ljava/lang/String;)V", Opcodes.ACC_PUBLIC);
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/Use.class", use("(Lorg/joml/Vector3f;)V"));

        assertEquals(0, WidenedParameters.adapt(classes, new Universe(List.of(Map.of(VEC, vec)))));
    }

    private static byte[] use(String desc) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Use", null, "java/lang/Object", null);
        MethodVisitor run = writer.visitMethod(Opcodes.ACC_STATIC, "run", "(Lorg/joml/Vector3f;)V", null, null);
        run.visitCode();
        run.visitTypeInsn(Opcodes.NEW, VEC);
        run.visitInsn(Opcodes.DUP);
        run.visitVarInsn(Opcodes.ALOAD, 0);
        run.visitMethodInsn(Opcodes.INVOKESPECIAL, VEC, "<init>", desc, false);
        run.visitInsn(Opcodes.RETURN);
        run.visitMaxs(3, 1);
        run.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static MethodInsnNode call(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (var insn : node.methods.getFirst().instructions) {
            if (insn instanceof MethodInsnNode call) return call;
        }
        throw new AssertionError("no call");
    }
}
