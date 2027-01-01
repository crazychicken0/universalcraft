package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoLightColorRulesTest {
    @Test
    void rewritesTheCommonLightGetterOverloadUsedByCreatePulley() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("LevelRenderer.getLightColor(")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String getter = "net/minecraft/world/level/BlockAndLightGetter";
        String state = "net/minecraft/world/level/block/state/BlockState";
        String pos = "net/minecraft/core/BlockPos";
        assertRewritten(rules, "(L" + getter + ";L" + state + ";L" + pos + ";)I", 3);
        assertRewritten(rules, "(L" + getter + ";L" + pos + ";)I", 2);
    }

    private static void assertRewritten(Rules rules, String desc, int args) {
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/PulleyLight", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "light", desc, null, null);
        method.visitCode();
        for (int i = 0; i < args; i++) method.visitVarInsn(Opcodes.ALOAD, i);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/client/renderer/LevelRenderer", "getLightColor", desc, false);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(args, args);
        method.visitEnd();
        writer.visitEnd();

        var converted = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(converted, 0);
        var call = (MethodInsnNode) converted.methods.getFirst().instructions.get(args);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertEquals("dev/universalcraft/shim/NeoClientCalls", call.owner);
        assertEquals(args == 2 ? "lightColorNoState" : "lightColor", call.name);
        assertEquals(desc, call.desc);
    }
}
