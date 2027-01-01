package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoFluidTypesTest {
    @Test
    void stateAndFluidCallsReturnTheCarriedTypeAndLeaveForgeCallsAlone() throws IOException {
        Rules rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("NeoFluidTypes.")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String neo = "net/neoforged/neoforge/fluids/FluidType";
        String forge = "net/minecraftforge/fluids/FluidType";
        for (String kind : List.of("Fluid", "FluidState")) {
            String owner = "net/minecraft/world/level/material/" + kind;
            var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Fluids", null, "java/lang/Object", null);
            for (String type : List.of(neo, forge)) {
                var method = writer.visitMethod(Opcodes.ACC_STATIC, "type", "(L" + owner + ";)L" + type + ";", null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getFluidType", "()L" + type + ";", false);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
            writer.visitEnd();
            var node = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(node, 0);
            var instructions = node.methods.getFirst().instructions;
            var call = (MethodInsnNode) instructions.get(1);
            assertEquals("dev/universalcraft/shim/NeoFluidTypes", call.owner);
            assertEquals(kind.equals("Fluid") ? "of" : "ofState", call.name);
            assertEquals(neo, ((TypeInsnNode) instructions.get(2)).desc);
            assertEquals(owner, ((MethodInsnNode) node.methods.get(1).instructions.get(1)).owner);
        }
    }
}
