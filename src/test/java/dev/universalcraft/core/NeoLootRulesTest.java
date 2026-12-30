package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoLootRulesTest {
    private static final String OWNER = "net/minecraft/world/level/storage/loot/functions/LootItemConditionalFunction";
    private static final String INSTANCE = "Lcom/mojang/serialization/codecs/RecordCodecBuilder$Instance;";
    private static final String PRODUCTS = "Lcom/mojang/datafixers/Products$P1;";
    private static final String COMMON = "(" + INSTANCE + ")" + PRODUCTS;
    private static final String SHIM = "dev/universalcraft/shim/NeoLootTestShim";

    private static byte[] mod() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/CustomLootFunction", null, OWNER, null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "common", COMMON, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, "commonFields", COMMON, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void neoforge1211ConditionalLootUsesLegacyListCodecBridge() {
        Rules rules = Rules.of(
                "<1.21.2:neoforge extend " + OWNER + " " + SHIM,
                "<1.21.2:neoforge call " + OWNER + ".commonFields" + COMMON + " NeoLootTestShim.legacyCommonFields");
        rules.sourceNeoForge("1.21.1");
        byte[] renamed = rules.classes(mod(), Map.of());
        ClassInfo own = ClassInfo.read(renamed);
        ClassWriter parentWriter = new ClassWriter(0);
        parentWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, OWNER, null, "java/lang/Object", null);
        parentWriter.visitEnd();
        ClassInfo parent = ClassInfo.read(parentWriter.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(own.name, own), Map.of(parent.name, parent)))))
                .accept(converted, 0);

        assertEquals(SHIM, converted.superName);
        boolean rewritten = false;
        for (AbstractInsnNode instruction : converted.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call) {
                rewritten |= call.owner.equals(SHIM) && call.name.equals("legacyCommonFields") && call.desc.equals(COMMON);
            }
            if (instruction instanceof FieldInsnNode) throw new AssertionError("unexpected field access");
        }
        assertTrue(rewritten);
    }

    @Test
    void oldDyeColorStreamCodecDescriptorUsesACompatibilityAccessor() {
        String owner = "net/minecraft/world/item/DyeColor";
        String desc = "Lnet/minecraft/network/codec/StreamCodec;";
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/DyeCodecUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "codec", "()" + desc, null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, owner, "STREAM_CODEC", desc);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        Rules rules = Rules.of("<1.21.2:neoforge get " + owner + ".STREAM_CODEC:" + desc + " NeoLootTestShim.dyeColorStreamCodec");
        rules.sourceNeoForge("1.21.1");
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo own = ClassInfo.read(renamed);
        ClassNode converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of(Map.of(own.name, own)))))
                .accept(converted, 0);

        boolean rewritten = false;
        for (AbstractInsnNode instruction : converted.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call) {
                rewritten |= call.owner.equals(SHIM) && call.name.equals("dyeColorStreamCodec") && call.desc.equals("()" + desc);
            }
            if (instruction instanceof FieldInsnNode) throw new AssertionError("unexpected field access");
        }
        assertTrue(rewritten);
    }

}
