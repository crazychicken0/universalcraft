package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemContainerContents26RulesTest {
    private static final String OWNER = "net/minecraft/world/item/component/ItemContainerContents";

    private static byte[] mod() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/ContainerUser", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "use", "(L" + OWNER + ";)V", null, null);
        m.visitCode();
        for (String[] call : new String[][] {
                {"stream", "()Ljava/util/stream/Stream;"},
                {"nonEmptyStream", "()Ljava/util/stream/Stream;"},
                {"nonEmptyItems", "()Ljava/lang/Iterable;"},
                {"nonEmptyItemsCopy", "()Ljava/util/List;"},
                {"getSlots", "()I"}}) {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, call[0], call[1], false);
            m.visitInsn(Opcodes.POP);
        }
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, "getStackInSlot", "(I)Lnet/minecraft/world/item/ItemStack;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void itemContainerContentsMethodsUseShims() throws IOException {
        Rules rules = Rules.load();
        for (String line : Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))) {
            if (line.contains("ItemContainerContents.")) rules.add(line.strip().replace("NeoCalls.", "Item26TestShim.").split("\\s+"));
        }
        rules.sourceNeoForge("1.21.1");
        ClassWriter target = new ClassWriter(0);
        target.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, OWNER, null, "java/lang/Object", null);
        target.visitEnd();
        ClassInfo info = ClassInfo.read(mod());
        ClassInfo targetInfo = ClassInfo.read(target.toByteArray());
        ClassNode out = new ClassNode();
        new ClassReader(rules.members(mod(), new Universe(List.of(Map.of(info.name, info), Map.of(targetInfo.name, targetInfo)))))
                .accept(out, 0);
        List<String> calls = new ArrayList<>();
        for (MethodNode method : out.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name);
            }
        }
        for (String shim : List.of(
                "dev/universalcraft/shim/Item26TestShim.containerStream",
                "dev/universalcraft/shim/Item26TestShim.containerNonEmptyStream",
                "dev/universalcraft/shim/Item26TestShim.containerNonEmptyItems",
                "dev/universalcraft/shim/Item26TestShim.containerNonEmptyItemsCopy",
                "dev/universalcraft/shim/Item26TestShim.containerSlots",
                "dev/universalcraft/shim/Item26TestShim.containerStackInSlot")) {
            assertTrue(calls.contains(shim), shim + " missing from " + calls);
        }
    }
}
