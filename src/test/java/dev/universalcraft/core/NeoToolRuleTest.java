package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NeoToolRuleTest {
    @Test
    void neo1211TagBasedToolRuleUses264HolderSetAdapter() throws IOException {
        String owner = "net/minecraft/world/item/component/Tool$Rule";
        String descriptor = "(Lnet/minecraft/tags/TagKey;F)L" + owner + ";";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/ToolRuleUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", descriptor, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.FLOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "minesAndDrops", descriptor, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("<1.21.2:neoforge call " + owner + ".minesAndDrops"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule.replace("NeoCalls.minesAndDrops", "NeoToolRuleTestShim.replacement"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        MethodInsnNode call = null;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("replacement", call.name);
        assertEquals(descriptor, call.desc);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void neo1211RegistryFreezeUsesTheTagSafeAdapter() throws IOException {
        String owner = "net/minecraft/core/MappedRegistry";
        String result = "Lnet/minecraft/core/Registry;";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/RegistryUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "freeze",
                "(L" + owner + ";)" + result, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "freeze", "()" + result, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 1);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("<1.21.2:neoforge call " + owner + ".freeze"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule.replace("Forge50Calls.freeze", "NeoToolRuleTestShim.freeze"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        MethodInsnNode call = null;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("freeze", call.name);
        assertEquals("(Lnet/minecraft/core/MappedRegistry;)" + result, call.desc);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void neo1211TimerQueueConstructorUsesThe26_4DefaultQueue() throws IOException {
        String owner = "net/minecraft/world/level/timers/TimerQueue";
        String callbacks = "net/minecraft/world/level/timers/TimerCallbacks";
        String descriptor = "(L" + callbacks + ";)V";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/TimerQueueUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make",
                "(L" + callbacks + ";)L" + owner + ";", null, null);
        method.visitCode();
        method.visitTypeInsn(Opcodes.NEW, owner);
        method.visitInsn(Opcodes.DUP);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", descriptor, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(3, 1);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("new " + owner))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule.replace("NeoCalls.timerQueue", "NeoToolRuleTestShim.timerQueue"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        MethodInsnNode call = null;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("timerQueue", call.name);
        assertEquals("(L" + callbacks + ";)L" + owner + ";", call.desc);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void neo1211RandomSequencesConstructorUsesThe26_4DefaultState() throws IOException {
        String owner = "net/minecraft/world/RandomSequences";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/RandomSequencesUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()L" + owner + ";", null, null);
        method.visitCode();
        method.visitTypeInsn(Opcodes.NEW, owner);
        method.visitInsn(Opcodes.DUP);
        method.visitInsn(Opcodes.LCONST_0);
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(J)V", false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(3, 0);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("new " + owner + "(J)V"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule.replace("NeoCalls.randomSequences", "NeoToolRuleTestShim.randomSequences"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        MethodInsnNode call = null;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("randomSequences", call.name);
        assertEquals("(J)Ljava/lang/Object;", call.desc);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void neo1211ResourceKeyArgumentUsesTheContextfulWrapperType() throws IOException {
        String oldOwner = "net/minecraft/commands/arguments/ResourceKeyArgument";
        String wrapper = "net/minecraft/commands/arguments/SerializableArgument$ContextfulBrigadierWrapper";
        String registry = "net/minecraft/resources/ResourceKey";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/KeyArgumentUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make",
                "(L" + registry + ";)L" + oldOwner + ";", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, oldOwner, "key", "(L" + registry + ";)L" + oldOwner + ";", false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 1);
        method.visitEnd();
        writer.visitEnd();

        var lines = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"));
        String classRule = lines.stream().filter(line -> line.startsWith("<1.21.2:neoforge class " + oldOwner)).findFirst().orElseThrow();
        String callRule = lines.stream().filter(line -> line.startsWith("<1.21.2:neoforge call " + wrapper + ".key")).findFirst().orElseThrow();
        Rules rules = Rules.of(classRule, callRule.replace("NeoCalls.resourceKey", "NeoToolRuleTestShim.resourceKey"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        assertEquals("(L" + registry + ";)L" + wrapper + ";", node.methods.get(0).desc);
        MethodInsnNode call = null;
        boolean castToWrapper = false;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
            if (instruction instanceof TypeInsnNode type && type.getOpcode() == Opcodes.CHECKCAST && type.desc.equals(wrapper)) castToWrapper = true;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("resourceKey", call.name);
        assertEquals("(L" + registry + ";)Ljava/lang/Object;", call.desc);
        assertTrue(castToWrapper);
    }

    @Test
    void neo1211SummonableEntitySuggestionFieldUsesThe26_4Provider() throws IOException {
        String owner = "net/minecraft/commands/synchronization/SuggestionProviders";
        String provider = "com/mojang/brigadier/suggestion/SuggestionProvider";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/EntitySuggestionsUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()L" + provider + ";", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, owner, "SUMMONABLE_ENTITIES", "L" + provider + ";");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("<1.21.2:neoforge get " + owner + ".SUMMONABLE_ENTITIES"))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule.replace("NeoCalls.summonableEntities", "NeoToolRuleTestShim.summonableEntities"));
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        converted = rules.members(converted, new Universe(java.util.List.of(Map.of(info.name, info))));
        ClassNode node = new ClassNode();
        new ClassReader(converted).accept(node, 0);

        MethodInsnNode call = null;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode invoked) call = invoked;
        }
        assertEquals("dev/universalcraft/shim/NeoToolRuleTestShim", call.owner);
        assertEquals("summonableEntities", call.name);
        assertEquals("()L" + provider + ";", call.desc);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }
}
