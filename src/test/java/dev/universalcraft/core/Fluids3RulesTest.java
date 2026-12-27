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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** fluids3.rules: a Forge 1.20.1 mod's direct subclass of ForgeFlowingFluid extends the 1.20.1-spreading shim. */
class Fluids3RulesTest {
    private static final String FORGE = "net/minecraftforge/fluids/ForgeFlowingFluid";
    private static final String PROPS = "(Lnet/minecraftforge/fluids/ForgeFlowingFluid$Properties;)V";

    /** Like Mantle's InvertedFluid: extends ForgeFlowingFluid, calls super(properties). */
    private static byte[] mod(String superName) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "mod/InvertedFluid", null, superName, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PROTECTED, "<init>", PROPS, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, superName, "<init>", PROPS, false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode convert(byte[] bytes, String source) throws java.io.IOException {
        Rules rules = Rules.load();
        rules.source(source, true);
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(bytes, Map.of())).accept(n, 0);
        return n;
    }

    private static String superCall(ClassNode n) {
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode c && c.name.equals("<init>")) return c.owner;
            }
        }
        return null;
    }

    @Test
    void forgeFlowingFluidSubclassExtendsTheShim() throws java.io.IOException {
        ClassNode n = convert(mod(FORGE), "1.20.1");
        assertEquals("dev/universalcraft/shim/Fluids3Forge", n.superName);
        assertEquals("dev/universalcraft/shim/Fluids3Forge", superCall(n), "the super constructor call goes to the shim");
    }

    @Test
    void otherSuperclassesAreLeftAlone() throws java.io.IOException {
        ClassNode n = convert(mod("java/lang/Object"), "1.20.1");
        assertEquals("java/lang/Object", n.superName);
        assertTrue(List.of("java/lang/Object").contains(superCall(n)));
    }
}
