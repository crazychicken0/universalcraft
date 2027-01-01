package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoBannerTooltipRulesTest {
    @Test
    void redirectsTheOldBannerTooltipHelperToPatternComponents() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("BannerItem.appendHoverTextFromBannerBlockEntityTag("))
                .toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String desc = "(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)V";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/FlagTooltip", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "append", desc, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/world/item/BannerItem",
                "appendHoverTextFromBannerBlockEntityTag", desc, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();

        var converted = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(converted, 0);
        var call = (MethodInsnNode) converted.methods.getFirst().instructions.get(2);
        assertEquals("dev/universalcraft/shim/NeoClientCalls", call.owner);
        assertEquals("bannerTooltip", call.name);
        assertEquals(desc, call.desc);
    }
}
