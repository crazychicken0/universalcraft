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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Older mods are told of the six equipment slots they know. The table a compiled switch looks a slot up in must still
 * have room for every slot, or a switch on a newer one (a horse's saddle) throws instead of doing nothing.
 */
class SwitchTableTest {
    private static final String SLOT = "net/minecraft/class_1304", DESC = "()[L" + SLOT + ";";

    private static String owner(String field) throws Exception {
        ClassWriter game = new ClassWriter(0);
        game.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, SLOT, null, "java/lang/Object", null);
        MethodVisitor v = game.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "values", DESC, null, null);
        v.visitCode();
        v.visitInsn(Opcodes.ACONST_NULL);
        v.visitInsn(Opcodes.ARETURN);
        v.visitMaxs(1, 0);
        v.visitEnd();
        game.visitEnd();

        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/A$1", null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, field, "[I", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, SLOT, "values", DESC, false);
        m.visitInsn(Opcodes.ARRAYLENGTH);
        m.visitIntInsn(Opcodes.NEWARRAY, Opcodes.T_INT);
        m.visitFieldInsn(Opcodes.PUTSTATIC, "mod/A$1", field, "[I");
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();

        byte[] mod = w.toByteArray();
        ClassInfo a = ClassInfo.read(mod), slot = ClassInfo.read(game.toByteArray());
        Rules rules = Rules.load();
        rules.source("1.20.1", true);
        byte[] out = rules.members(mod, new Universe(List.of(Map.of(a.name, a, slot.name, slot))));
        ClassNode n = new ClassNode();
        new ClassReader(out == null ? mod : out).accept(n, 0);
        for (MethodNode x : n.methods) for (AbstractInsnNode i : x.instructions) if (i instanceof MethodInsnNode c) return c.owner;
        return null;
    }

    @Test
    void switchTablesKeepEverySlot() throws Exception {
        assertEquals(SLOT, owner("$SwitchMap$net$minecraft$world$entity$EquipmentSlot"));
        assertEquals("dev/universalcraft/shim/T24Enums", owner("COUNTS"));
    }
}
