package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoDataGenRulesTest {
    @Test
    void datagenRuntimeGuardRoutesToFalseOutsideDataGeneration() throws IOException {
        String owner = "net/neoforged/neoforge/data/loading/DatagenModLoader";
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/DatagenUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "datagen", "()Z", null, null);
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "isRunningDataGen", "()Z", false);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("call " + owner + ".isRunningDataGen()Z"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        ClassNode node = new ClassNode();
        new ClassReader(rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info)))))
                .accept(node, 0);

        boolean routed = false;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call) {
                routed |= call.getOpcode() == Opcodes.INVOKESTATIC
                        && call.owner.equals("dev/universalcraft/shim/N21DataGen")
                        && call.name.equals("isRunning") && call.desc.equals("()Z");
            }
        }
        assertTrue(routed);
    }
}
