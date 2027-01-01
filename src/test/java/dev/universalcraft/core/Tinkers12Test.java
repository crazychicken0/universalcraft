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
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers12: a call rule whose shim gives a supertype (26.4's command arguments), and tinkers12's rules loading. */
class Tinkers12Test {
    private static final String MAKE = "lib/Arg.make()Llib/Arg;";

    /** pass: make() straight into take(CharSequence); keep: make() into a local; give: make() returned as CharSequence. */
    private static byte[] mod() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Cmd", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "pass", "()V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "lib/Arg", "make", "()Llib/Arg;", false);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "lib/Use", "take", "(Ljava/lang/CharSequence;)V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "keep", "()V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "lib/Arg", "make", "()Llib/Arg;", false);
        m.visitVarInsn(Opcodes.ASTORE, 0);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "give", "()Ljava/lang/CharSequence;", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "lib/Arg", "make", "()Llib/Arg;", false);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static List<String> code(ClassNode n, String method) {
        MethodNode m = n.methods.stream().filter(x -> x.name.equals(method)).findFirst().orElseThrow();
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name);
            if (i instanceof TypeInsnNode t && i.getOpcode() == Opcodes.CHECKCAST) out.add("cast " + t.desc);
        }
        return out;
    }

    @Test
    void aSupertypeShimNeedsNoCastWhereTheValueIsTakenAsThatType() {
        Rules rules = Rules.of("call " + MAKE + " T12TestShim.make");
        byte[] mod = mod();
        ClassInfo arg = new ClassInfo("lib/Arg", Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        ClassInfo info = ClassInfo.read(mod);
        ClassNode n = new ClassNode();
        new ClassReader(rules.members(mod, new Universe(List.of(Map.of(info.name, info, arg.name, arg))))).accept(n, 0);
        assertEquals(List.of("dev/universalcraft/shim/T12TestShim.make", "lib/Use.take"), code(n, "pass"));
        assertEquals(List.of("dev/universalcraft/shim/T12TestShim.make"), code(n, "give"));
        // Anywhere else the old type is still what the code has, so the cast stays (and would fail, as it should).
        assertEquals(List.of("dev/universalcraft/shim/T12TestShim.make", "cast lib/Arg"), code(n, "keep"));
    }

    @Test
    void theOldProjectileDispenserIsTheShimForOldMods() throws java.io.IOException {
        Rules rules = Rules.load(); // also checks every shim tinkers12.rules names
        for (String version : List.of("1.20.1", "1.21.1")) {
            rules.source(version, true);
            ClassWriter w = new ClassWriter(0);
            w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Arrows", null, "net/minecraft/class_2965", null);
            w.visitEnd();
            ClassNode n = new ClassNode();
            new ClassReader(rules.classes(w.toByteArray(), Map.of())).accept(n, 0);
            assertEquals("dev/universalcraft/shim/T12ProjectileDispense", n.superName, version);
        }
    }

    @Test
    void theProjectileDispenserShimSupportsBothLegacyOverridesAndNewItemConstructor() throws Exception {
        assertFalse(java.lang.reflect.Modifier.isAbstract(dev.universalcraft.shim.T12ProjectileDispense.class.getModifiers()));
        dev.universalcraft.shim.T12ProjectileDispense.class.getConstructor(net.minecraft.world.item.Item.class);
    }
}
