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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoResourceConditionRulesTest {
    private static final String OWNER = "net/mehvahdjukaar/moonlight/api/platform/RegHelper";
    private static final String DESC = "(Lnet/minecraft/resources/Identifier;Ljava/util/function/Predicate;)V";

    @Test
    void convertedMoonlightConditionCallsGoToTheUniversalConditionBridge() throws IOException {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/ConditionUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register", DESC, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, "registerSimpleRecipeCondition", DESC, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("call " + OWNER + ".registerSimpleRecipeCondition"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(info.name, info)))))
                .accept(converted, 0);

        boolean rewritten = false;
        for (AbstractInsnNode instruction : converted.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call) {
                rewritten |= call.owner.equals("dev/universalcraft/shim/NeoResourceConditions")
                        && call.name.equals("registerSimple") && call.desc.equals(DESC) && call.getOpcode() == Opcodes.INVOKESTATIC;
            }
        }
        assertTrue(rewritten);
    }
}
