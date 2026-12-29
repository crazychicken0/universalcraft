package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordsTest {
    private static final String GONE = "net/minecraft/core/dispenser/BlockSource";

    private static ClassInfo info(String name, int access, String... interfaces) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, access, name, null, "java/lang/Object", interfaces);
        w.visitEnd();
        return ClassInfo.read(w.toByteArray());
    }

    @Test
    void aFormerImplementationIsCopiedWhereItIsPassed() {
        Map<String, ClassInfo> classes = new HashMap<>();
        classes.put("mod/Source", info("mod/Source", Opcodes.ACC_PUBLIC, GONE));
        Universe now = new Universe(List.of(classes));

        ClassNode user = new ClassNode();
        user.name = "mod/User";
        user.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "use", "()V", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, "mod/Source"));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "mod/Source", "<init>", "()V", false));
        m.instructions.add(new IntInsnNode(Opcodes.BIPUSH, 7));
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/User", "consume", "(L" + GONE + ";I)V", false);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 3;
        m.maxLocals = 0;
        user.methods.add(m);

        assertTrue(Records.translate(user, now, new ArrayList<>()));
        List<String> made = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) made.add(c.name);
        }
        assertEquals(List.of("<init>", "blockSource", "consume"), made);
        assertEquals(2, m.maxLocals);
    }

    @Test
    void aFormerImplementationLosesTheInterface() {
        ClassNode source = new ClassNode();
        source.name = "mod/Source";
        source.interfaces = new ArrayList<>(List.of(GONE));
        assertTrue(Records.translate(source, new Universe(List.of()), new ArrayList<>()));
        assertEquals(List.of(), source.interfaces);
    }
}