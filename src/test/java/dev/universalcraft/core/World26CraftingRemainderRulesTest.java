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

class World26CraftingRemainderRulesTest {
    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/RemainderUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "remainder",
                "(Lnet/minecraft/world/item/Item;)Lnet/minecraft/world/item/Item;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, "net/minecraft/world/item/Item", "craftingRemainingItem",
                "Lnet/minecraft/world/item/Item;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        MethodVisitor setter = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "setRemainder",
                "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/Item;)V", null, null);
        setter.visitCode();
        setter.visitVarInsn(Opcodes.ALOAD, 0);
        setter.visitVarInsn(Opcodes.ALOAD, 1);
        setter.visitFieldInsn(Opcodes.PUTFIELD, "net/minecraft/world/item/Item", "craftingRemainingItem",
                "Lnet/minecraft/world/item/Item;");
        setter.visitInsn(Opcodes.RETURN);
        setter.visitMaxs(0, 0);
        setter.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void oldItemFieldReadsAndWritesUseThe26ItemTemplateAdapter() throws IOException {
        Rules rules = Rules.load();
        List<String> targetRules = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.startsWith("<26.4 get net/minecraft/world/item/Item.craftingRemainingItem:")
                        || line.startsWith("<26.4 put net/minecraft/world/item/Item.craftingRemainingItem:"))
                .toList();
        assertTrue(targetRules.size() == 2, targetRules.toString());
        targetRules.forEach(line -> rules.add(line.split("\\s+")));
        rules.sourceNeoForge("1.21.1");

        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo info = ClassInfo.read(renamed);
        ClassWriter itemWriter = new ClassWriter(0);
        itemWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "net/minecraft/world/item/Item", null, "java/lang/Object", null);
        itemWriter.visitField(Opcodes.ACC_PRIVATE, "craftingRemainingItem", "Lnet/minecraft/world/item/ItemStackTemplate;", null, null);
        itemWriter.visitEnd();
        ClassInfo item = ClassInfo.read(itemWriter.toByteArray());
        ClassWriter templateWriter = new ClassWriter(0);
        templateWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "net/minecraft/world/item/ItemStackTemplate", null, "java/lang/Object", null);
        templateWriter.visitEnd();
        ClassInfo template = ClassInfo.read(templateWriter.toByteArray());

        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(info.name, info),
                Map.of(item.name, item, template.name, template))))).accept(converted, 0);
        List<String> calls = new ArrayList<>();
        for (MethodNode method : converted.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
            }
        }
        assertTrue(calls.contains("dev/universalcraft/shim/T21Items.craftingRemainingItem(Lnet/minecraft/world/item/Item;)Lnet/minecraft/world/item/Item;"),
                calls.toString());
        assertTrue(calls.contains("dev/universalcraft/shim/T21Items.setCraftingRemainingItem(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/Item;)V"),
                calls.toString());
    }

}
