package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldgenProcessorSuperclassTest {
    @Test
    void oldStructureProcessorSubclassesUseAClassThatImplementsTheTargetInterface() {
        String old = "net/minecraft/world/level/levelgen/structure/templatesystem/StructureProcessor";
        String shim = "dev/universalcraft/shim/W26StructureProcessor";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/SchematicProcessor", null, old, null);
        writer.visitEnd();

        Rules rules = Rules.of("<26.4 extend " + old + " " + shim);
        rules.source("1.21.1", true);
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());

        assertEquals(shim, new ClassReader(converted).getSuperName());
    }
}
