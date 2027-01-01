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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoonlightPostEffectsRulesTest {
    @Test
    void redirectsLegacyCallsEvenWhenTheOldHelperIsPresent() throws IOException {
        String helper = "net/mehvahdjukaar/moonlight/api/client/PostShadersHelper";
        String desc = "(Lnet/minecraft/resources/Identifier;L" + helper + "$Group;)V";
        Rules rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains(helper + ".toggleEffect(")).toArray(String[]::new));
        var original = new ClassWriter(0);
        original.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, helper, null, "java/lang/Object", null);
        original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_NATIVE,
                "toggleEffect", desc, null, null).visitEnd();
        original.visitEnd();
        var game = new Universe(List.of(Map.of(helper, ClassInfo.read(original.toByteArray()))));
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "demo/HeadShader", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "tick", desc, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, helper, "toggleEffect", desc, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();
        for (String version : List.of("1.21.1", "26.4")) {
            rules.sourceNeoForge(version);
            var node = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), game)).accept(node, 0);
            var call = (MethodInsnNode) node.methods.getFirst().instructions.get(2);
            boolean old = version.equals("1.21.1");
            assertEquals(old ? "dev/universalcraft/shim/MoonlightPostEffects" : helper, call.owner);
            assertEquals(old ? "toggle" : "toggleEffect", call.name);
            assertEquals(old ? "(Lnet/minecraft/resources/Identifier;Ljava/lang/Object;)V" : desc, call.desc);
        }
    }
}
