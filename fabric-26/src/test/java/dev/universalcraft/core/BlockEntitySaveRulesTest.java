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

class BlockEntitySaveRulesTest {
    @Test
    void oldHolderLookupSaveWithoutMetadataCallPassesHolderGetterProvider() throws Exception {
        String owner = "net/minecraft/world/level/block/entity/BlockEntity";
        String oldDesc = "(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;";
        String newDesc = "(Lnet/minecraft/core/HolderGetter$Provider;)Lnet/minecraft/nbt/CompoundTag;";
        String rule = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules")).stream()
                .filter(line -> line.contains(" adapt " + owner + ".saveWithoutMetadata" + oldDesc)).findFirst().orElseThrow();
        var rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");

        var fixture = new ClassWriter(0);
        fixture.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/OldDisplayTile", null, "java/lang/Object", null);
        var method = fixture.visitMethod(Opcodes.ACC_STATIC, "save", "(L" + owner + ";Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "saveWithoutMetadata", oldDesc, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(2, 2);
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
        assertEquals(owner, calls.getFirst().owner);
        assertEquals("saveWithoutMetadata", calls.getFirst().name);
        assertEquals(newDesc, calls.getFirst().desc);
    }
}
