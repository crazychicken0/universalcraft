package dev.universalcraft.core;

import dev.universalcraft.shim.Compat26;
import dev.universalcraft.shim.T25Server26;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FluidAndDye26Test {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void fluidComparisonUsesTheRegisteredTypeIncludingTheMergedVanillaFlowingState() {
        assertTrue(Compat26.stateIsFluid(Fluids.WATER.getSource(), Fluids.WATER));
        assertTrue(Compat26.stateIsFluid(Fluids.WATER.getFlowing(2), Fluids.WATER));
        assertFalse(Compat26.stateIsFluid(Fluids.WATER.getSource(), Fluids.LAVA));
        assertFalse(Compat26.stateIsFluid(Fluids.EMPTY.defaultFluidState(), null));
    }

    @Test
    void diffuseColorsHaveTheLegacyAlphaAndRgbChannels() {
        int[] palette = {0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA, 0xFF474F52,
                0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};
        for (DyeColor dye : DyeColor.values()) assertEquals(palette[dye.getId()], T25Server26.diffuseColor(dye));
    }

    @Test
    void oldCallsUseTheShimsAndTagChecksRemainIntact() throws IOException {
        String state = "net/minecraft/world/level/material/FluidState";
        String dye = "net/minecraft/world/item/DyeColor";
        String fluid = "Lnet/minecraft/world/level/material/Fluid;";
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/minecraft26.rules"))
                .stream().filter(s -> s.endsWith("Compat26.stateIsFluid") || s.endsWith("T25Server26.diffuseColor"))
                .toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "demo/Interactions", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_STATIC, "check",
                "(L" + state + ";" + fluid + "Lnet/minecraft/tags/TagKey;L" + dye + ";)I", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, state, "is", "(" + fluid + ")Z", false);
        method.visitInsn(Opcodes.POP);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 2);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, state, "is", "(Lnet/minecraft/tags/TagKey;)Z", false);
        method.visitInsn(Opcodes.POP);
        method.visitVarInsn(Opcodes.ALOAD, 3);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, dye, "getTextureDiffuseColor", "()I", false);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        try (var stateClass = getClass().getResourceAsStream("/" + state + ".class");
                var dyeClass = getClass().getResourceAsStream("/" + dye + ".class")) {
            var game = new Universe(List.of(Map.of(state, ClassInfo.read(stateClass.readAllBytes()),
                    dye, ClassInfo.read(dyeClass.readAllBytes()))));
            var converted = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), game)).accept(converted, 0);
            var code = converted.methods.getFirst().instructions;
            var isFluid = (MethodInsnNode) code.get(2);
            assertEquals("dev/universalcraft/shim/Compat26", isFluid.owner);
            assertEquals("stateIsFluid", isFluid.name);
            assertEquals("(L" + state + ";" + fluid + ")Z", isFluid.desc);
            assertEquals(state, ((MethodInsnNode) code.get(6)).owner);
            var diffuse = (MethodInsnNode) code.get(9);
            assertEquals("dev/universalcraft/shim/T25Server26", diffuse.owner);
            assertEquals("diffuseColor", diffuse.name);
            assertEquals("(L" + dye + ";)I", diffuse.desc);
        }
    }
}
