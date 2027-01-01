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

class Input26RulesTest {
    @Test
    void neoForgeKeyRegistrationResolvesNamesAndChangesContextAfterRegistration() throws IOException {
        var lines = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/input2-26.rules"));
        var rules = Rules.of(lines.stream().filter(s -> !s.isBlank() && !s.startsWith("#")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String mapping = "net/minecraft/client/KeyMapping";
        String input = "com/mojang/blaze3d/platform/InputConstants";
        String neo = "net/neoforged/neoforge/client/settings/";
        String forge = "net/minecraftforge/client/settings/";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Keys", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register", "(L" + mapping + ";)I", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETSTATIC, neo + "KeyConflictContext", "GUI", "L" + neo + "KeyConflictContext;");
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, mapping, "setKeyConflictContext", "(L" + neo + "IKeyConflictContext;)V", false);
        method.visitLdcInsn("scancode.z");
        method.visitMethodInsn(Opcodes.INVOKESTATIC, input, "getKey", "(Ljava/lang/String;)L" + input + "$Key;", false);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, input + "$Key", "getValue", "()I", false);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(2, 1);
        method.visitEnd();
        writer.visitEnd();

        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        var converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of()))).accept(converted, 0);
        var code = converted.methods.getFirst().instructions;
        assertEquals(forge + "KeyConflictContext", ((FieldInsnNode) code.get(1)).owner);
        var setter = (MethodInsnNode) code.get(2);
        assertEquals("dev/universalcraft/shim/InputKeys", setter.owner);
        assertEquals("(L" + mapping + ";L" + forge + "IKeyConflictContext;)V", setter.desc);
        assertEquals("namedKey", ((MethodInsnNode) code.get(4)).name);
        assertEquals("valueOf", ((MethodInsnNode) code.get(5)).name);
    }
}
