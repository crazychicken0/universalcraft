package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class World26PackMetadataRulesTest {
    @Test
    void legacyPackMetadataTypeUsesTheClientTypeOn26_4() throws IOException {
        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.startsWith("field net/minecraft/server/packs/metadata/pack/PackMetadataSection.TYPE:"))
                .findFirst().orElseThrow();
        Rules rules = Rules.load();
        rules.add(rule.split("\\s+"));
        rules.source("1.21.1", true);

        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/PackTypeUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "get",
                "()Lnet/minecraft/server/packs/metadata/MetadataSectionType;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC,
                "net/minecraft/server/packs/metadata/pack/PackMetadataSection", "TYPE",
                "Lnet/minecraft/server/packs/metadata/MetadataSectionType;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        byte[] adapted = rules.members(writer.toByteArray(), new Universe(List.of(Map.of())));
        new ClassReader(adapted).accept(converted, 0);
        FieldInsnNode field = (FieldInsnNode) converted.methods.getFirst().instructions.getFirst();
        assertEquals("FALLBACK_TYPE", field.name);
    }
}
