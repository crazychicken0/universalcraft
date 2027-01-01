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

class MainRenderTargetRulesTest {
    @Test
    void rewritesBothCallsInTheSetupStencilRequest() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("Minecraft.getMainRenderTarget(") || line.contains("RenderTarget.enableStencil("))
                .toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String client = "net/minecraft/client/Minecraft";
        String target = "com/mojang/blaze3d/pipeline/RenderTarget";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Setup", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "setup", "()V", null, null);
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC, client, "getInstance", "()L" + client + ";", false);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, client, "getMainRenderTarget", "()L" + target + ";", false);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, target, "enableStencil", "()V", false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        var converted = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(converted, 0);
        var code = converted.methods.getFirst().instructions;
        var lookup = (MethodInsnNode) code.get(1);
        assertEquals(Opcodes.INVOKESTATIC, lookup.getOpcode());
        assertEquals("dev/universalcraft/shim/NeoClientCalls", lookup.owner);
        assertEquals("mainRenderTarget", lookup.name);
        assertEquals("(L" + client + ";)L" + target + ";", lookup.desc);
        var stencil = (MethodInsnNode) code.get(2);
        assertEquals(Opcodes.INVOKESTATIC, stencil.getOpcode());
        assertEquals(lookup.owner, stencil.owner);
        assertEquals("enableStencil", stencil.name);
        assertEquals("(L" + target + ";)V", stencil.desc);
    }
}
