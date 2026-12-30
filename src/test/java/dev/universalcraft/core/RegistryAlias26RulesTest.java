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

class RegistryAlias26RulesTest {
    private static final String OWNER = "net/minecraft/core/DefaultedRegistry";
    private static final String DESC = "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;)V";
    private static final String SHIM = "RegistryAliasTestShim.registryAlias";

    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/RegistryAliasUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "alias",
                "(L" + OWNER + ";Lnet/minecraft/resources/Identifier;Lnet/minecraft/resources/Identifier;)V", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitVarInsn(Opcodes.ALOAD, 2);
        method.visitMethodInsn(Opcodes.INVOKEINTERFACE, OWNER, "addAlias", DESC, true);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void oldNeoForgeAliasCallsAreDeferredThroughTheCompatibilityRegistry() {
        Rules rules = Rules.of("<1.21.2:neoforge call " + OWNER + ".addAlias" + DESC + " " + SHIM);
        rules.sourceNeoForge("1.21.1");
        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassWriter targetWriter = new ClassWriter(0);
        targetWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE,
                OWNER, null, "java/lang/Object", null);
        targetWriter.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "addAlias", DESC, null, null).visitEnd();
        targetWriter.visitEnd();
        ClassInfo target = ClassInfo.read(targetWriter.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed,
                new Universe(List.of(Map.of(info.name, info), Map.of(target.name, target))))).accept(converted, 0);

        List<String> calls = new ArrayList<>();
        for (MethodNode method : converted.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
            }
        }
        assertTrue(calls.contains("dev/universalcraft/shim/RegistryAliasTestShim.registryAlias(Lnet/minecraft/core/Registry;"
                + "Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;)V"), calls.toString());
    }
}
