package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockColorShimRulesTest {
    @Test
    void neoForgeBlockColourKeepsTheLightGetterMethodSoLambdasImplementIt() throws IOException {
        var dir = Path.of("src/main/resources/universalcraft/rules");
        var lines = new ArrayList<String>();
        for (String file : List.of("client26-26.rules", "neo1211-26.rules")) {
            for (String line : Files.readAllLines(dir.resolve(file))) {
                String clean = line.replaceAll("(^|\s)#.*", "").strip();
                if (!clean.isEmpty()) lines.add(clean);
            }
        }
        Rules rules = Rules.of(lines.toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");

        String oldColor = "net/minecraft/client/color/block/BlockColor";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Color", null, "java/lang/Object", new String[]{oldColor});
        String desc = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;"
                + "Lnet/minecraft/core/BlockPos;I)I";
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "getColor", desc, null, null);
        method.visitCode();
        method.visitInsn(Opcodes.ICONST_0);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(1, 5);
        method.visitEnd();
        writer.visitEnd();

        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        converted = rules.members(converted, new Universe(List.of()));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);
        assertEquals(List.of("dev/universalcraft/shim/N21BlockColor"), node.interfaces);
        String expected = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndLightGetter;"
                + "Lnet/minecraft/core/BlockPos;I)I";
        assertEquals(expected, node.methods.getFirst().desc);
    }
}
