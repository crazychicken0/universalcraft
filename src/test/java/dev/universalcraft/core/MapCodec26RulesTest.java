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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class MapCodec26RulesTest {
    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/MapCodecUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "codec",
                "(Lcom/mojang/serialization/MapCodec;)Lcom/mojang/serialization/MapCodec;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "com/mojang/serialization/MapCodec", "codec",
                "()Lcom/mojang/serialization/MapCodec;", true);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void removedMapCodecIdentityCallUsesShim() throws IOException {
        Rules rules = Rules.load();
        String targetRule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.startsWith("<26.4 call com/mojang/serialization/MapCodec.codec()Lcom/mojang/serialization/MapCodec;"))
                .findFirst().orElseThrow();
        rules.add(targetRule.split("\\s+"));
        rules.source("1.21.1", true);
        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassWriter targetWriter = new ClassWriter(0);
        targetWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE,
                "com/mojang/serialization/MapCodec", null, "java/lang/Object", null);
        targetWriter.visitEnd();
        ClassInfo targetMapCodec = ClassInfo.read(targetWriter.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(info.name, info), Map.of(targetMapCodec.name, targetMapCodec)))))
                .accept(converted, 0);
        List<String> calls = new ArrayList<>();
        for (MethodNode method : converted.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
            }
        }
        assertTrue(calls.contains("dev/universalcraft/shim/W26World.mapCodecValue(Lcom/mojang/serialization/MapCodec;)Lcom/mojang/serialization/MapCodec;"),
                calls.toString());
    }
}
