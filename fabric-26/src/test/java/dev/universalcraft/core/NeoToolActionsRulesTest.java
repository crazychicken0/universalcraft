package dev.universalcraft.core;

import dev.universalcraft.forge.ForgeTools;
import dev.universalcraft.shim.NeoToolActions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NeoToolActionsRulesTest {
    @Test
    void bridgesItemAndBlockQueriesWithoutChangingForgeDescriptors() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains("NeoToolActions.")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String ability = "Lnet/neoforged/neoforge/common/ItemAbility;";
        String action = "Lnet/minecraftforge/common/ToolAction;";
        String stack = "net/minecraft/world/item/ItemStack";
        String state = "net/minecraft/world/level/block/state/BlockState";
        String modify = "Lnet/minecraft/world/item/context/UseOnContext;" + ability + "Z)L" + state + ";";
        record Query(String owner, String name, String descriptor, String bridge) {}
        for (var query : List.of(
                new Query(stack, "canPerformAction", "(" + ability + ")Z", "stack"),
                new Query("net/minecraft/world/item/Item", "canPerformAction", "(L" + stack + ";" + ability + ")Z", "item"),
                new Query(state, "getToolModifiedState", "(" + modify, "state"),
                new Query("net/minecraft/world/level/block/Block", "getToolModifiedState", "(L" + state + ";" + modify, "block"))) {
            var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Tool", null, "java/lang/Object", null);
            for (String input : List.of(ability, action)) {
                String descriptor = query.descriptor.replace(ability, input);
                String signature = "(L" + query.owner + ";" + descriptor.substring(1);
                var method = writer.visitMethod(Opcodes.ACC_STATIC, "query", signature, null, null);
                method.visitCode();
                int slot = 0;
                for (Type type : Type.getArgumentTypes(signature)) method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), slot++);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, query.owner, query.name, descriptor, false);
                method.visitInsn(Type.getReturnType(signature).getOpcode(Opcodes.IRETURN));
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
            writer.visitEnd();
            var node = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(node, 0);
            var neo = (MethodInsnNode) node.methods.getFirst().instructions.getLast().getPrevious();
            assertEquals(Opcodes.INVOKESTATIC, neo.getOpcode());
            assertEquals(Type.getInternalName(NeoToolActions.class), neo.owner);
            assertEquals(query.bridge, neo.name);
            var forge = (MethodInsnNode) node.methods.getLast().instructions.getLast().getPrevious();
            assertEquals(Opcodes.INVOKEVIRTUAL, forge.getOpcode());
            assertEquals(query.descriptor.replace(ability, action), forge.desc);
        }
    }

    private record Ability(String name) {}
    private static final Ability CUSTOM = new Ability("test:custom");
    private interface NativeExtension {
        default boolean canPerformAction(ItemStack stack, Ability action) { return action == CUSTOM; }
    }

    @Test
    void nativeInterfaceAnswerTakesPrecedenceAndForgeReceivesItsOwnInternedAction() {
        class Both implements NativeExtension, ForgeTools.ItemAccess {
            public boolean canPerformAction(ItemStack stack, ToolAction action) { throw new AssertionError(); }
        }
        assertTrue(NeoToolActions.item(new Both(), null, CUSTOM));
        assertFalse(NeoToolActions.item(new Both(), null, new Ability(CUSTOM.name())));
        ToolAction custom = ToolAction.get(CUSTOM.name());
        ForgeTools.ItemAccess forge = (stack, action) -> action == custom;
        assertTrue(NeoToolActions.item(forge, null, CUSTOM));
        assertFalse(NeoToolActions.item(forge, null, new Ability("axe_custom")));
    }

    @Test
    void blockOverrideReceivesTheOriginalAbilityAndSimulationFlag() {
        class CustomBlock {
            boolean simulated;
            public BlockState getToolModifiedState(BlockState state, UseOnContext context, Ability ability, boolean simulate) {
                assertSame(CUSTOM, ability);
                simulated = simulate;
                return null;
            }
        }
        var block = new CustomBlock();
        assertNull(NeoToolActions.block(block, null, null, CUSTOM, true));
        assertTrue(block.simulated);
        assertNull(NeoToolActions.block(block, null, null, CUSTOM, false));
        assertFalse(block.simulated);
    }
}
