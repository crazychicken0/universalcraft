package dev.universalcraft.core;

import dev.universalcraft.shim.NeoTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.TagKey;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoForgeTagsRuleTest {
    @Test
    void ironNuggetsFieldBecomesTheEquivalentCommonTag() throws IOException {
        assertEquals("c:nuggets/iron", NeoTags.ironNuggets().location().toString());
        Rules rules = Rules.load();
        rules.sourceNeoForge("1.21.1");
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/TrackMaterial", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "tag", "()Lnet/minecraft/tags/TagKey;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/Tags$Items", "NUGGETS_IRON", "Lnet/minecraft/tags/TagKey;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        new ClassReader(rules.members(renamed, new Universe(java.util.List.of(Map.of())))).accept(converted, 0);
        MethodInsnNode call = java.util.Arrays.stream(converted.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).findFirst().orElseThrow();

        assertEquals("dev/universalcraft/shim/NeoTags", call.owner);
        assertEquals("ironNuggets", call.name);
        assertEquals("()Lnet/minecraft/tags/TagKey;", call.desc);
    }

    @Test
    void relocationNotSupportedFieldBecomesTheCommonBlockTag() throws IOException {
        assertEquals("c:relocation_not_supported", NeoTags.blocksRelocationNotSupported().location().toString());
        Rules rules = Rules.load();
        rules.sourceNeoForge("1.21.1");
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/BlockRules", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "tag", "()Lnet/minecraft/tags/TagKey;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/Tags$Blocks", "RELOCATION_NOT_SUPPORTED", "Lnet/minecraft/tags/TagKey;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        new ClassReader(rules.members(renamed, new Universe(java.util.List.of(Map.of())))).accept(converted, 0);
        MethodInsnNode call = java.util.Arrays.stream(converted.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).findFirst().orElseThrow();

        assertEquals("dev/universalcraft/shim/NeoTags", call.owner);
        assertEquals("blocksRelocationNotSupported", call.name);
        assertEquals("()Lnet/minecraft/tags/TagKey;", call.desc);
    }

    @Test
    void foodsDoughFieldBecomesTheCommonItemTag() throws IOException {
        assertEquals("c:foods/dough", NeoTags.foodsDough().location().toString());
        Rules rules = Rules.load();
        rules.sourceNeoForge("1.21.1");
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/RecipeTags", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "tag", "()Lnet/minecraft/tags/TagKey;", null, null);
        method.visitCode();
        method.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/Tags$Items", "FOODS_DOUGH", "Lnet/minecraft/tags/TagKey;");
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        new ClassReader(rules.members(renamed, new Universe(java.util.List.of(Map.of())))).accept(converted, 0);
        MethodInsnNode call = java.util.Arrays.stream(converted.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).findFirst().orElseThrow();

        assertEquals("dev/universalcraft/shim/NeoTags", call.owner);
        assertEquals("foodsDough", call.name);
        assertEquals("()Lnet/minecraft/tags/TagKey;", call.desc);
    }
}
