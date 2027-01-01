package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class World26MenuScreenAccessorRulesTest {
    @Test
    void quarkMenuScreenInvokerCallsThe26CompatibilityRegistrationShim() throws IOException {
        String rule = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/gui26.rules"))
                .stream().filter(line -> line.contains("call org/violetmoon/quark/mixin/mixins/client/accessor/AccessorMenuScreens.invokeRegister"))
                .findFirst().orElseThrow();
        Rules rules = Rules.load();
        rules.add(rule.split("\\s+"));
        rules.sourceNeoForge("1.21.1");

        String caller = "org/violetmoon/quark/addons/oddities/module/BackpackModule$Client";
        String accessor = "org/violetmoon/quark/mixin/mixins/client/accessor/AccessorMenuScreens";
        String descriptor = "(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/gui/screens/MenuScreens$ScreenConstructor;)V";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, caller, null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register", descriptor, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, accessor, "invokeRegister", descriptor, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        var mixin = new ClassWriter(0);
        mixin.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                accessor, null, "java/lang/Object", null);
        mixin.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "invokeRegister", descriptor, null, null).visitEnd();
        mixin.visitEnd();
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(),
                new Universe(List.of(Converter.infos(Map.of(accessor + ".class", mixin.toByteArray())))))).accept(converted, 0);
        MethodInsnNode call = (MethodInsnNode) converted.methods.getFirst().instructions.get(2);
        assertEquals("dev/universalcraft/shim/GuiScreens", call.owner);
        assertEquals("registerMenuScreen", call.name);
    }
}
