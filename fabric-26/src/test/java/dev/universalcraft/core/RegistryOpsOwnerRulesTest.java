package dev.universalcraft.core;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderOwner;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistryOpsOwnerRulesTest {
    @Test
    void legacyRegistryOwnerUsesTheGetterThatOwnsHolders() throws Exception {
        String owner = "net/minecraft/resources/RegistryOps";
        String descriptor = "(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;";
        String rule = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules")).stream()
                .filter(line -> line.startsWith("adapt " + owner + ".owner" + descriptor)).findFirst().orElseThrow();
        var rules = Rules.of(rule);
        var fixture = new ClassWriter(0);
        fixture.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/LegacyCodec", null, "java/lang/Object", null);
        var method = fixture.visitMethod(Opcodes.ACC_STATIC, "lookup", "(L" + owner + ";"
                + descriptor.substring(1), null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "owner", descriptor, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        fixture.visitEnd();
        byte[] target;
        try (var in = getClass().getResourceAsStream("/" + owner + ".class")) {
            target = in.readAllBytes();
        }
        var converted = new ClassNode();
        var universe = new Universe(List.of(Converter.infos(Map.of(owner + ".class", target))));
        new ClassReader(rules.members(fixture.toByteArray(), universe)).accept(converted, 0);
        var calls = java.util.Arrays.stream(converted.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).toList();
        assertEquals(1, calls.size());
        assertEquals("getter", calls.getFirst().name);
        assertEquals(descriptor, calls.getFirst().desc);
        assertTrue(HolderOwner.class.isAssignableFrom(HolderGetter.class));
    }
}
