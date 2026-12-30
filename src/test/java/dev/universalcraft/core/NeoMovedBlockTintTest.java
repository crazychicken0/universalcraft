package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoMovedBlockTintTest {
    @Test
    void neo1211BlockAndTintGetterMovesToServerSafeBlockAndLightGetter() throws IOException {
        String old = "net/minecraft/world/level/BlockAndTintGetter";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/FluidUser", null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_PRIVATE, "level", "L" + old + ";", null, null).visitEnd();
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "updateBlockState", "(L" + old + ";)V", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitInsn(Opcodes.ACONST_NULL);
        method.visitMethodInsn(Opcodes.INVOKEINTERFACE, old, "getBlockState", "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", true);
        method.visitInsn(Opcodes.POP);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("<1.21.2:neoforge class " + old))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        assertEquals("Lnet/minecraft/world/level/BlockAndLightGetter;", node.fields.get(0).desc);
        assertEquals("(Lnet/minecraft/world/level/BlockAndLightGetter;)V", node.methods.get(0).desc);
        assertEquals("net/minecraft/world/level/BlockAndLightGetter",
                ((org.objectweb.asm.tree.MethodInsnNode) node.methods.get(0).instructions.get(2)).owner);
    }
}
