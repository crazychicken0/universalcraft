package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A mod's override of a hook that calls super must reach the hook of the game class. Sent to the shim, which calls the
 * hook virtually, it would come back to the override and never end.
 */
class HookSuperCallTest {
    /** Calls in a mod class that extends the owner and has one method which calls the member with the given opcode. */
    private static List<String> calls(String owner, String name, String desc, int opcode) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Child", null, owner, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "test", desc, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.visitVarInsn(t.getOpcode(Opcodes.ILOAD), slot);
            slot += t.getSize();
        }
        m.visitMethodInsn(opcode, owner, name, desc, false);
        m.visitInsn(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN));
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] mod = w.toByteArray();
        ClassInfo child = ClassInfo.read(mod), game = new ClassInfo(owner, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        ClassNode n = new ClassNode();
        new ClassReader(Rules.load().members(mod, new Universe(List.of(Map.of(child.name, child, owner, game))))).accept(n, 0);
        List<String> out = new ArrayList<>();
        for (MethodNode x : n.methods) for (AbstractInsnNode i : x.instructions) {
            if (i instanceof MethodInsnNode c) out.add((c.getOpcode() == Opcodes.INVOKESPECIAL ? "super " : "") + c.owner + "." + c.name);
        }
        return out;
    }

    private static void check(String owner, String name, String desc, String hook, String shim) throws Exception {
        assertEquals(List.of("super " + owner + "." + hook), calls(owner, name, desc, Opcodes.INVOKESPECIAL), "a super call");
        assertEquals(List.of("dev/universalcraft/shim/" + shim), calls(owner, name, desc, Opcodes.INVOKEVIRTUAL), "any other call");
    }

    @Test
    void slotSetBackground() throws Exception {
        check("net/minecraft/class_1735", "setBackground", "(Lnet/minecraft/class_2960;Lnet/minecraft/class_2960;)Lnet/minecraft/class_1735;",
                "universalcraft$setBackground", "T19Slots.setBackground");
    }

    @Test
    void slotGetNoItemIcon() throws Exception {
        check("net/minecraft/class_1735", "method_7679", "()Lcom/mojang/datafixers/util/Pair;", "universalcraft$getNoItemIcon", "T19Slots.getNoItemIcon");
    }

    @Test
    void mobEffectGetCurativeItems() throws Exception {
        check("net/minecraft/class_1291", "getCurativeItems", "()Ljava/util/List;", "universalcraft$getCurativeItems", "T7Effects.effectCurativeItems");
    }

    @Test
    void itemCanBeHurtBy() throws Exception {
        check("net/minecraft/class_1792", "method_24357", "(Lnet/minecraft/class_1282;)Z", "universalcraft$canBeHurtBy", "T21Items.canBeHurtBy");
    }
}
