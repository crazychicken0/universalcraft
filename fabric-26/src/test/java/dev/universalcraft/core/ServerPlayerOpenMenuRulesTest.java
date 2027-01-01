package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerPlayerOpenMenuRulesTest {
    @Test
    void oldOpenMenuWithBlockPosUsesThe26Shim() throws Exception {
        String owner = "net/minecraft/server/level/ServerPlayer";
        String oldDesc = "(Lnet/minecraft/world/MenuProvider;Lnet/minecraft/core/BlockPos;)Ljava/util/OptionalInt;";
        String newDesc = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/MenuProvider;Lnet/minecraft/core/BlockPos;)Ljava/util/OptionalInt;";
        String rule = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/client26-26.rules")).stream()
                .filter(line -> line.contains("call " + owner + ".openMenu" + oldDesc)).findFirst().orElseThrow();

        var rules = Rules.of(rule);
        var fixture = new ClassWriter(0);
        fixture.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/OldCrate", null, "java/lang/Object", null);
        var method = fixture.visitMethod(Opcodes.ACC_STATIC, "open", "(L" + owner + ";Lnet/minecraft/world/MenuProvider;Lnet/minecraft/core/BlockPos;)Ljava/util/OptionalInt;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitVarInsn(Opcodes.ALOAD, 2);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "openMenu", oldDesc, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(3, 3);
        method.visitEnd();
        fixture.visitEnd();

        byte[] target;
        try (var in = getClass().getResourceAsStream("/" + owner + ".class")) {
            target = in.readAllBytes();
        }
        var universe = new Universe(List.of(Converter.infos(Map.of(owner + ".class", target))));
        var converted = new ClassNode();
        new ClassReader(rules.members(fixture.toByteArray(), universe)).accept(converted, 0);
        var calls = java.util.Arrays.stream(converted.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).toList();
        assertEquals(1, calls.size());
        assertEquals("dev/universalcraft/shim/NeoCalls", calls.getFirst().owner);
        assertEquals("openMenuAt", calls.getFirst().name);
        assertEquals(newDesc, calls.getFirst().desc);
    }
}
