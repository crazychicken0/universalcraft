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

import static org.junit.jupiter.api.Assertions.assertTrue;

/** fluids2.rules: Forge's Entity.getFluidTypeHeight (as Mantle's and Tinkers' burning fluid blocks call it). */
class Fluids2RulesTest {
    private static final String ENTITY = "net/minecraft/class_1297", TYPE = "Lnet/minecraftforge/fluids/FluidType;";

    private static byte[] mod() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Burning", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "inside", "(L" + ENTITY + ";" + TYPE + ")Z", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ENTITY, "getFluidTypeHeight", "(" + TYPE + ")D", false);
        m.visitInsn(Opcodes.DCONST_0);
        m.visitInsn(Opcodes.DCMPL);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void fluidTypeHeightGoesToTheShim() throws java.io.IOException {
        Rules rules = Rules.load();
        rules.source("1.20.1", true);
        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassNode n = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(info.name, info))))).accept(n, 0);
        List<String> calls = new ArrayList<>();
        for (MethodNode mn : n.methods) {
            for (AbstractInsnNode i : mn.instructions) if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        }
        // The shim's descriptor carries the names of the game the shim was built against.
        assertTrue(calls.stream().anyMatch(c -> c.startsWith("dev/universalcraft/shim/Fluids2Calls.getFluidTypeHeight(L") && c.endsWith(TYPE + ")D")), calls.toString());
        assertTrue(calls.stream().noneMatch(c -> c.startsWith(ENTITY + ".getFluidTypeHeight")), calls.toString());
    }
}
