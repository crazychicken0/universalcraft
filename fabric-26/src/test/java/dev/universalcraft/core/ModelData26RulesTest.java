package dev.universalcraft.core;

import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsSimpleBakedModel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ModelData26RulesTest {
    @Test
    void neoForgeVirtualViewsReadModelDataAndTessellateWithoutRequiringClientTint() throws IOException {
        var dir = Path.of("src/main/resources/universalcraft/rules");
        var lines = new ArrayList<>(Files.readAllLines(dir.resolve("neo1211-26.rules")));
        lines.addAll(Files.readAllLines(dir.resolve("models26.rules")));
        String view = "net/minecraft/world/level/BlockAndTintGetter";
        String data = "net/neoforged/neoforge/client/model/data/ModelData";
        var rules = Rules.of(lines.stream().filter(s -> s.contains("class " + view + " ") || s.contains("class " + data + " ")
                || s.contains("Getter.getModelData(") || s.contains("ModelBlockRenderer.tesselateBlock(")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");

        String pos = "Lnet/minecraft/core/BlockPos;";
        String currentView = Type.getDescriptor(BlockAndLightGetter.class);
        String currentData = Type.getDescriptor(ModelData.class);
        var lookup = convert(rules, true, view, "getModelData", "(" + pos + ")L" + data + ";");
        assertEquals(Opcodes.INVOKESTATIC, lookup.getOpcode());
        assertEquals("dev/universalcraft/shim/NeoClientCalls", lookup.owner);
        assertEquals("lightModelData", lookup.name);
        assertEquals("(" + currentView + pos + ")" + currentData, lookup.desc);

        String renderer = "net/minecraft/client/renderer/block/ModelBlockRenderer";
        String args = "Ldev/universalcraft/shim/ModelsBakedModel;Lnet/minecraft/world/level/block/state/BlockState;" + pos
                + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JI";
        String end = "Lnet/minecraft/client/renderer/rendertype/RenderType;)V";
        var draw = convert(rules, false, renderer, "tesselateBlock", "(L" + view + ";" + args + "L" + data + ";" + end);
        assertEquals(Opcodes.INVOKESTATIC, draw.getOpcode());
        assertEquals("dev/universalcraft/shim/ModelsRender", draw.owner);
        assertEquals("tesselateBlock", draw.name);
        assertEquals("(L" + renderer + ";" + currentView + args + currentData + end, draw.desc);
    }

    @Test
    void defaultModelPreservesVirtualDataAndClientViewsDispatchToNeoForgeOverrides() {
        var virtual = ModelData.of(new ModelProperty<Boolean>(), true);
        ModelsBakedModel base = new ModelsSimpleBakedModel(List.of(), Map.of(), false, false, false, null, null, null);
        assertSame(virtual, base.getModelData((BlockAndLightGetter) null, null, null, virtual));
        ModelsBakedModel converted = new ModelsSimpleBakedModel(List.of(), Map.of(), false, false, false, null, null, null) {
            @Override
            public ModelData getModelData(BlockAndLightGetter level, BlockPos pos, BlockState state, ModelData data) {
                return virtual;
            }
        };
        assertSame(virtual, converted.getModelData((BlockAndTintGetter) null, null, null, ModelData.EMPTY));
    }

    private static MethodInsnNode convert(Rules rules, boolean itf, String owner, String name, String desc) {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Render", null, "java/lang/Object", null);
        String forward = "(L" + owner + ";" + desc.substring(1);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "forward", forward, null, null);
        method.visitCode();
        int slot = 0;
        for (Type arg : Type.getArgumentTypes(forward)) {
            method.visitVarInsn(arg.getOpcode(Opcodes.ILOAD), slot);
            slot += arg.getSize();
        }
        method.visitMethodInsn(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, owner, name, desc, itf);
        method.visitInsn(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN));
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        var converted = new ClassNode();
        new ClassReader(rules.members(renamed, new Universe(List.of()))).accept(converted, 0);
        return (MethodInsnNode) converted.methods.getFirst().instructions.getLast().getPrevious();
    }
}
