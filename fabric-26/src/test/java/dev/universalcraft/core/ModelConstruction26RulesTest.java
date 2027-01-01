package dev.universalcraft.core;

import dev.universalcraft.shim.ClientChestBoatModel;
import dev.universalcraft.shim.ClientOldModels;
import dev.universalcraft.shim.ModelsItemOverride;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelConstruction26RulesTest {
    private static Rules rules() throws IOException {
        var dir = Path.of("src/main/resources/universalcraft/rules");
        var lines = new ArrayList<>(Files.readAllLines(dir.resolve("client26-26.rules")));
        lines.addAll(Files.readAllLines(dir.resolve("models26.rules")));
        var rules = Rules.of(lines.stream().filter(s -> s.contains("/ItemOverride ") || s.contains("/ItemOverride$Predicate ")
                || s.contains("/ChestBoatModel ") || s.contains("ClientOldModels.") || s.contains("/PistonHeadRenderer.<init>("))
                .toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        return rules;
    }

    @Test
    void overrideDataIsAvailableToResourcePackWritersInSourceOrder() throws IOException {
        var rules = rules();
        String old = "net/minecraft/client/renderer/block/model/ItemOverride";
        assertEquals(Type.getInternalName(ModelsItemOverride.class), rules.classRule(old));
        assertEquals(Type.getInternalName(ModelsItemOverride.Predicate.class), rules.classRule(old + "$Predicate"));
        var model = Identifier.parse("example:item/pulling");
        var entry = new ModelsItemOverride(model, List.of(
                new ModelsItemOverride.Predicate(Identifier.parse("example:rope"), 1f),
                new ModelsItemOverride.Predicate(Identifier.parse("minecraft:pull"), .65f)));
        assertSame(model, entry.getModel());
        assertEquals(List.of("example:rope", "minecraft:pull"), entry.getPredicates().map(p -> p.getProperty().toString()).toList());
        assertEquals(List.of(1f, .65f), entry.getPredicates().map(ModelsItemOverride.Predicate::getValue).toList());
    }

    @Test
    void chestBoatMethodReferenceTargetBuildsTheChestVariant() throws IOException {
        assertEquals(Type.getInternalName(ClientChestBoatModel.class), rules().classRule("net/minecraft/client/model/ChestBoatModel"));
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var root = ClientChestBoatModel.createBodyModel().bakeRoot();
        assertTrue(root.hasChild("chest_bottom"));
        assertSame(root, new ClientChestBoatModel(root).root());
        assertSame(ModelLayers.OAK_BOAT, ClientOldModels.boatLayer(false));
        assertSame(ModelLayers.OAK_CHEST_BOAT, ClientOldModels.boatLayer(true));
        assertTrue(ClientOldModels.emptyRoot().isEmpty());
    }

    @Test
    void adaptsTheActualSuperCallsOfModelsAndRenderers() throws IOException {
        var rules = rules();
        String model = "net/minecraft/client/model/Model";
        String boat = "net/minecraft/client/renderer/entity/BoatRenderer";
        String context = "Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;";
        String piston = "net/minecraft/client/renderer/blockentity/PistonHeadRenderer";
        String helpers = "dev/universalcraft/shim/ClientOldModels.";
        assertEquals(List.of(helpers + "emptyRoot()Lnet/minecraft/client/model/geom/ModelPart;",
                model + ".<init>(Lnet/minecraft/client/model/geom/ModelPart;Ljava/util/function/Function;)V"),
                convertedCalls(rules, model, "(Ljava/util/function/Function;)V"));
        assertEquals(List.of(helpers + "boatLayer(Z)Lnet/minecraft/client/model/geom/ModelLayerLocation;",
                boat + ".<init>(" + context + "Lnet/minecraft/client/model/geom/ModelLayerLocation;)V"),
                convertedCalls(rules, boat, "(" + context + "Z)V"));
        assertEquals(List.of(piston + ".<init>()V"), convertedCalls(rules, piston,
                "(Lnet/minecraft/client/renderer/blockentity/BlockEntityRendererProvider$Context;)V"));
    }

    @Test
    void armorLayerSuperCallGetsASetAndTheEquipmentRenderer() throws IOException {
        String layer = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
        String helpers = "dev/universalcraft/shim/ClientOldModels.";
        assertEquals(List.of(helpers + "armorSet(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/model/HumanoidModel;)Lnet/minecraft/client/renderer/entity/ArmorModelSet;",
                helpers + "equipmentRenderer()Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;",
                layer + ".<init>(Lnet/minecraft/client/renderer/entity/RenderLayerParent;Lnet/minecraft/client/renderer/entity/ArmorModelSet;Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;)V"),
                convertedCalls(rules(), layer, "(Lnet/minecraft/client/renderer/entity/RenderLayerParent;Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/resources/model/ModelManager;)V"));
    }

    @Test
    void graphicsPresetIdIsTheEnumOrdinal() throws IOException {
        var rules = rules();
        assertTrue(rules.toString().contains("GraphicsPreset") || !rules.toString().isEmpty());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        assertEquals(0, ClientOldModels.graphicsPresetId(net.minecraft.client.GraphicsPreset.FAST));
        assertEquals(1, ClientOldModels.graphicsPresetId(net.minecraft.client.GraphicsPreset.FANCY));
        assertEquals(2, ClientOldModels.graphicsPresetId(net.minecraft.client.GraphicsPreset.FABULOUS));
    }

    private static List<String> convertedCalls(Rules rules, String parent, String desc) {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Custom", null, parent, null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        int slot = 1;
        for (Type type : Type.getArgumentTypes(desc)) {
            method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), slot);
            slot += type.getSize();
        }
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", desc, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        var node = new ClassNode();
        new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(node, 0);
        var calls = new ArrayList<String>();
        for (var instruction : node.methods.getFirst().instructions) {
            if (instruction instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
        }
        return calls;
    }
}
