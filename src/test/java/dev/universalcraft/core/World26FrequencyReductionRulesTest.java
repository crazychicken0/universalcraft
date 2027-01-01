package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;

class World26FrequencyReductionRulesTest {
    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/FrequencyCodecUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "codec",
                "()Lcom/mojang/serialization/Codec;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC,
                "net/minecraft/world/level/levelgen/structure/placement/StructurePlacement$FrequencyReductionMethod",
                "CODEC", "Lcom/mojang/serialization/Codec;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void oldFrequencyReductionCodecOwnerMovesIntoSpreadingPlacement() throws IOException {
        Rules rules = Rules.load();
        String targetRule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.startsWith("<26.4 class net/minecraft/world/level/levelgen/structure/placement/StructurePlacement$FrequencyReductionMethod"))
                .findFirst().orElseThrow();
        rules.add(targetRule.split("\\s+"));
        rules.source("1.21.1", true);

        ClassNode converted = new ClassNode();
        new ClassReader(rules.classes(mod(), Map.of())).accept(converted, 0);
        List<String> fields = new ArrayList<>();
        for (MethodNode method : converted.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field) fields.add(field.owner + "." + field.name + ":" + field.desc);
            }
        }
        assertTrue(fields.contains("net/minecraft/world/level/levelgen/structure/placement/AbstractSpreadingStructurePlacement$FrequencyReductionMethod.CODEC:Lcom/mojang/serialization/Codec;"),
                fields.toString());
    }
}
