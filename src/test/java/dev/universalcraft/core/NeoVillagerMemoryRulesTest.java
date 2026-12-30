package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoVillagerMemoryRulesTest {
    private static final String OWNER = "net/minecraft/world/entity/npc/villager/Villager";
    private static final String TYPE = "Lcom/google/common/collect/ImmutableList;";

    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/VillagerMemoryUser", null, "java/lang/Object", null);
        MethodVisitor get = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "get", "()" + TYPE, null, null);
        get.visitCode();
        get.visitFieldInsn(Opcodes.GETSTATIC, OWNER, "MEMORY_TYPES", TYPE);
        get.visitInsn(Opcodes.ARETURN);
        get.visitMaxs(0, 0);
        get.visitEnd();
        MethodVisitor set = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "set", "(" + TYPE + ")V", null, null);
        set.visitCode();
        set.visitVarInsn(Opcodes.ALOAD, 0);
        set.visitFieldInsn(Opcodes.PUTSTATIC, OWNER, "MEMORY_TYPES", TYPE);
        set.visitInsn(Opcodes.RETURN);
        set.visitMaxs(0, 0);
        set.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void missingVillagerMemoryFieldReadsAndWritesUseTheCompatibilityList() {
        assertRules("<1.21.2:neoforge", rules -> rules.sourceNeoForge("1.21.1"));
        assertRules("<1.21.2:forge", rules -> rules.source("1.20.1", true));
    }

    private static void assertRules(String scope, java.util.function.Consumer<Rules> source) {
        Rules rules = Rules.of(
                scope + " get " + OWNER + ".MEMORY_TYPES:" + TYPE + " NeoVillagerMemoryTestShim.memoryTypes",
                scope + " put " + OWNER + ".MEMORY_TYPES:" + TYPE + " NeoVillagerMemoryTestShim.setMemoryTypes");
        source.accept(rules);
        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassWriter targetWriter = new ClassWriter(0);
        targetWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", null);
        targetWriter.visitEnd();
        ClassInfo target = ClassInfo.read(targetWriter.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed,
                new Universe(List.of(Map.of(info.name, info), Map.of(target.name, target))))).accept(converted, 0);

        List<String> calls = new ArrayList<>();
        for (MethodNode method : converted.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
                if (instruction instanceof FieldInsnNode field) calls.add(field.owner + "." + field.name + field.desc);
            }
        }
        assertTrue(calls.contains("dev/universalcraft/shim/NeoVillagerMemoryTestShim.memoryTypes()" + TYPE), calls.toString());
        assertTrue(calls.contains("dev/universalcraft/shim/NeoVillagerMemoryTestShim.setMemoryTypes(" + TYPE + ")V"), calls.toString());
    }
}
