package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoDataMapRulesTest {
    @Test
    void carriedDataMapLookupsOnHoldersAndReferencesBecomeServerReads() throws IOException {
        String holder = "net/minecraft/core/Holder";
        String ref = holder + "$Reference";
        String deferred = "net/neoforged/neoforge/registries/DeferredHolder";
        String type = "Lnet/neoforged/neoforge/registries/datamaps/DataMapType;";
        Universe game = new Universe(List.of(Map.of(
                holder, new ClassInfo(holder, Opcodes.ACC_INTERFACE, "java/lang/Object", List.of()),
                ref, new ClassInfo(ref, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of(holder)))));
        Rules rules = Rules.load();
        rules.sourceNeoForge("1.21.1");
        for (String owner : List.of(holder, ref, deferred)) {
            ClassWriter writer = new ClassWriter(0);
            writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/Fuel", null, "java/lang/Object", null);
            var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "fuel",
                    "(L" + owner + ";" + type + ")Ljava/lang/Object;", null, null);
            method.visitCode();
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitVarInsn(Opcodes.ALOAD, 1);
            boolean itf = owner.equals(holder);
            method.visitMethodInsn(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, owner,
                    "getData", "(" + type + ")Ljava/lang/Object;", itf);
            method.visitInsn(Opcodes.ARETURN);
            method.visitMaxs(2, 2);
            method.visitEnd();
            writer.visitEnd();

            ClassNode converted = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), game)).accept(converted, 0);
            var read = (MethodInsnNode) converted.methods.getFirst().instructions.get(2);
            assertEquals(Opcodes.INVOKESTATIC, read.getOpcode());
            assertEquals("dev/universalcraft/shim/NeoDataMaps", read.owner);
            assertEquals("getData", read.name);
            assertEquals("(Lnet/minecraft/core/Holder;Ljava/lang/Object;)Ljava/lang/Object;", read.desc);
        }
    }

    @Test
    void registrationUsesTheRenamedWorldRegistryListOn26_4() throws IOException {
        String owner = "net/minecraft/resources/RegistryDataLoader";
        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains(owner + ".WORLDGEN_REGISTRIES:")).findFirst().orElseThrow();
        Rules rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/RegistryHooks", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "registries", "()Ljava/util/List;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, owner, "WORLDGEN_REGISTRIES", "Ljava/util/List;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(converted, 0);
        var read = (FieldInsnNode) converted.methods.getFirst().instructions.getFirst();
        assertEquals("WORLD_REGISTRIES", read.name);
    }
}
