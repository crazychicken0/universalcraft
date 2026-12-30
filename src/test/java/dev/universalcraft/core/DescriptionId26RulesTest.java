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

class DescriptionId26RulesTest {
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String BLOCK_ITEM = "net/minecraft/world/item/BlockItem";

    private static byte[] modItem() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/CustomBlockItem", null, BLOCK_ITEM, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "getDescriptionId", "()Ljava/lang/String;", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "mod/CustomBlockItem", "getOrCreateDescriptionId", "()Ljava/lang/String;", false);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        MethodVisitor s = w.visitMethod(Opcodes.ACC_PUBLIC, "superId", "()Ljava/lang/String;", null, null);
        s.visitCode();
        s.visitVarInsn(Opcodes.ALOAD, 0);
        s.visitMethodInsn(Opcodes.INVOKESPECIAL, BLOCK_ITEM, "getDescriptionId", "()Ljava/lang/String;", false);
        s.visitInsn(Opcodes.ARETURN);
        s.visitMaxs(0, 0);
        s.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void noArgGetDescriptionIdIsAdaptedAndSuperOrCreateCallsUseShims() throws IOException {
        Rules rules = Rules.load();
        for (String line : Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/hooks26-26.rules"))) {
            String t = line.strip();
            if (!t.isEmpty() && !t.startsWith("#") && t.contains("DescriptionId")) rules.add(t.replace("H26Items.", "Item26TestShim.").split("\\s+"));
        }
        rules.source("1.21.1", true);

        ClassWriter iw = new ClassWriter(0);
        iw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, ITEM, null, "java/lang/Object", null);
        // as in 26.4: the method is still there, but final
        MethodVisitor id = iw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "getDescriptionId", "()Ljava/lang/String;", null, null);
        id.visitCode();
        id.visitInsn(Opcodes.ACONST_NULL);
        id.visitInsn(Opcodes.ARETURN);
        id.visitMaxs(1, 1);
        id.visitEnd();
        iw.visitEnd();
        ClassWriter bw = new ClassWriter(0);
        bw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, BLOCK_ITEM, null, ITEM, null);
        bw.visitEnd();

        byte[] raw = modItem();
        ClassInfo modInfo = ClassInfo.read(raw);
        ClassInfo itemInfo = ClassInfo.read(iw.toByteArray());
        ClassInfo blockItemInfo = ClassInfo.read(bw.toByteArray());
        ClassNode out = new ClassNode();
        new ClassReader(rules.members(raw, new Universe(List.of(
                Map.of(modInfo.name, modInfo),
                Map.of(itemInfo.name, itemInfo, blockItemInfo.name, blockItemInfo)))))
                .accept(out, 0);

        List<String> names = out.methods.stream().map(m -> m.name + m.desc).toList();
        assertTrue(names.contains("universalcraft$getDescriptionId()Ljava/lang/String;"), names.toString());
        List<String> calls = new ArrayList<>();
        for (MethodNode method : out.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name);
            }
        }
        assertTrue(calls.contains("dev/universalcraft/shim/Item26TestShim.orCreateDescriptionId"), calls.toString());
        // the super call stays one: a shim would reach the mod's own override again
        assertTrue(calls.contains(BLOCK_ITEM + ".getDescriptionId"), calls.toString());
    }
}
