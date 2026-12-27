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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** fluids26.rules: Forge's supplier constructors and getFluid on liquid blocks and buckets (intermediary names). */
class Fluids26RulesTest {
    private static final String LIQUID = "net/minecraft/class_2404", BUCKET = "net/minecraft/class_1755";
    private static final String BLOCK_PROPS = "Lnet/minecraft/class_4970$class_2251;", ITEM_PROPS = "Lnet/minecraft/class_1792$class_1793;";

    /** A Forge 1.20.1 mod class: its own liquid block subclass, or a class that makes one and a bucket. */
    private static byte[] mod(boolean subclass) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, subclass ? "mod/GooBlock" : "mod/Goo", null, subclass ? LIQUID : "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "(Ljava/util/function/Supplier;" + BLOCK_PROPS + ITEM_PROPS + ")V", null, null);
        m.visitCode();
        m.visitTypeInsn(Opcodes.NEW, LIQUID);
        m.visitInsn(Opcodes.DUP);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, LIQUID, "<init>", "(Ljava/util/function/Supplier;" + BLOCK_PROPS + ")V", false);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, LIQUID, "getFluid", "()Lnet/minecraft/class_3609;", false);
        m.visitInsn(Opcodes.POP);
        m.visitTypeInsn(Opcodes.NEW, BUCKET);
        m.visitInsn(Opcodes.DUP);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 2);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, BUCKET, "<init>", "(Ljava/util/function/Supplier;" + ITEM_PROPS + ")V", false);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BUCKET, "getFluid", "()Lnet/minecraft/class_3611;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
            }
        }
        return out;
    }

    private static ClassNode convert(byte[] bytes) throws java.io.IOException {
        Rules rules = Rules.load();
        rules.source("1.20.1", true);
        ClassNode n = new ClassNode();
        byte[] renamed = rules.classes(bytes, Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(info.name, info))))).accept(n, 0);
        return n;
    }

    @Test
    void supplierConstructorsAndGetFluid() throws java.io.IOException {
        List<String> calls = calls(convert(mod(false)));
        assertTrue(calls.stream().anyMatch(c -> c.startsWith("dev/universalcraft/shim/FluidsCalls.liquidBlock(Ljava/util/function/Supplier;")), calls.toString());
        assertTrue(calls.stream().anyMatch(c -> c.startsWith("dev/universalcraft/shim/FluidsCalls.bucketItem(Ljava/util/function/Supplier;")), calls.toString());
        assertTrue(calls.stream().anyMatch(c -> c.startsWith("dev/universalcraft/shim/FluidsCalls.liquidFluid(")), calls.toString());
        assertTrue(calls.stream().anyMatch(c -> c.startsWith("dev/universalcraft/shim/FluidsCalls.bucketFluid(")), calls.toString());
        assertTrue(calls.stream().noneMatch(c -> c.contains("<init>")), "no Forge-only constructor is left: " + calls);
    }

    @Test
    void forgeSubclassesExtendTheShims() throws java.io.IOException {
        assertEquals("dev/universalcraft/shim/FluidsLiquidBlock", convert(mod(true)).superName);
    }
}
