package dev.universalcraft.core;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FluidExtensionRulesTest {
    private static final String STACK = "net/neoforged/neoforge/fluids/FluidStack";
    private static final String EXTENSION = Type.getInternalName(IClientFluidTypeExtensions.class);

    @Test
    void stackCallsUseTheBaseValuesUnlessTheModOverridesThem() throws Exception {
        Rules rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("IClientFluidTypeExtensions.")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        var writer = simpleClass("test/Extension", EXTENSION);
        // A mod that overrides only stack tint. The result identifies the argument passed through the bridge.
        var tint = writer.visitMethod(Opcodes.ACC_PUBLIC, "getTintColor", "(L" + STACK + ";)I", null, null);
        tint.visitCode();
        tint.visitVarInsn(Opcodes.ALOAD, 1);
        tint.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "hashCode", "()I", false);
        tint.visitInsn(Opcodes.IRETURN);
        tint.visitMaxs(1, 2);
        tint.visitEnd();
        for (String name : List.of("getStillTexture", "getFlowingTexture", "getOverlayTexture", "getTintColor")) {
            boolean color = name.equals("getTintColor");
            String result = color ? "I" : Type.getDescriptor(Identifier.class);
            var read = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read" + name,
                    "(L" + EXTENSION + ";L" + STACK + ";)" + result, null, null);
            read.visitCode();
            read.visitVarInsn(Opcodes.ALOAD, 0);
            read.visitVarInsn(Opcodes.ALOAD, 1);
            read.visitMethodInsn(Opcodes.INVOKEINTERFACE, EXTENSION, name, "(L" + STACK + ";)" + result, true);
            read.visitInsn(color ? Opcodes.IRETURN : Opcodes.ARETURN);
            read.visitMaxs(2, 2);
            read.visitEnd();
        }
        writer.visitEnd();
        byte[] original = writer.toByteArray();
        var now = new Universe(List.of(Converter.infos(Map.of("test/Extension.class", original))));
        var loader = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define(byte[] data) { return defineClass(null, data, 0, data.length); }
        };
        var stack = loader.define(simpleClass(STACK).toByteArray()).getConstructor().newInstance();
        var extension = loader.define(rules.members(original, now));
        IClientFluidTypeExtensions base = new IClientFluidTypeExtensions() {
            public Identifier getStillTexture() { return Identifier.parse("test:still"); }
            public Identifier getFlowingTexture() { return Identifier.parse("test:flow"); }
            public Identifier getOverlayTexture() { return Identifier.parse("test:overlay"); }
            public int getTintColor() { return 123; }
            public int getTintColor(FluidState state, BlockAndTintGetter view, BlockPos pos) { return 456; }
        };
        for (var read : extension.getDeclaredMethods()) {
            if (!read.getName().startsWith("read")) continue;
            var expected = IClientFluidTypeExtensions.class.getMethod(read.getName().substring(4)).invoke(base);
            assertEquals(expected, read.invoke(null, base, stack), read.getName());
        }
        var override = (IClientFluidTypeExtensions) extension.getConstructor().newInstance();
        assertEquals(stack.hashCode(), override.getTintColor(stack));
        assertEquals(456, base.getTintColor(null, (BlockAndLightGetter) null, null));
    }

    private static ClassWriter simpleClass(String name, String... interfaces) {
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", interfaces);
        var ctor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(1, 1);
        ctor.visitEnd();
        return writer;
    }
}
