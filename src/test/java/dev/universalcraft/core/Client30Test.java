package dev.universalcraft.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.shim.Client30Skulls;
import dev.universalcraft.shim.ClientOldPiglinHeadModel;
import dev.universalcraft.shim.ClientOldSkullModel;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.PiglinHeadModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import org.joml.Matrix4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Area client30: old skull models and SkullBlockRenderer.renderSkull. */
class Client30Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** A mod's old skull model that records what it was posed with. */
    static final class Recording extends ClientOldSkullModel {
        final List<float[]> posed = new ArrayList<>();
        final List<Matrix4f> drawnAt = new ArrayList<>();

        @Override
        public void method_2821(float mouth, float yRot, float xRot) {
            posed.add(new float[] {mouth, yRot, xRot});
        }

        @Override
        public void method_2828(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
            drawnAt.add(new Matrix4f(poseStack.last().pose()));
        }
    }

    @Test
    void theOldSetupAnimGetsTheStatesValues() {
        Recording model = new Recording();
        Client30Skulls.setupAnim(model, 0.25F, 90.0F, 10.0F);
        model.setupAnim(Client30Skulls.state(1.0F, 2.0F, 3.0F));
        assertArrayEquals(new float[] {0.25F, 90.0F, 10.0F}, model.posed.get(0));
        assertArrayEquals(new float[] {1.0F, 2.0F, 3.0F}, model.posed.get(1));
    }

    @Test
    void renderSkullPosesWithMouthYawAndNoPitchAndRestoresThePose() {
        Recording model = new Recording();
        PoseStack pose = new PoseStack();
        MultiBufferSource buffers = type -> (VertexConsumer) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {VertexConsumer.class}, (p, m, args) -> p);
        Client30Skulls.renderSkull(Direction.NORTH, 45.0F, 0.5F, pose, buffers, 0xF000F0, model, null);
        assertArrayEquals(new float[] {0.5F, 45.0F, 0.0F}, model.posed.get(0));
        assertTrue(pose.isEmpty(), "the pose is popped");
    }

    @Test
    void anOldPiglinHeadIsPosedAsTheGamePosesIt() {
        LayerDefinition layer = LayerDefinition.create(PiglinHeadModel.createHeadModel(), 64, 64);
        ModelPart a = layer.bakeRoot(), b = layer.bakeRoot();
        new ClientOldPiglinHeadModel(a).method_2821(0.3F, 30.0F, 15.0F);
        new PiglinHeadModel(b).setupAnim(Client30Skulls.state(0.3F, 30.0F, 15.0F));
        ModelPart ha = a.getChild("head"), hb = b.getChild("head");
        assertEquals(hb.yRot, ha.yRot);
        assertEquals(hb.xRot, ha.xRot);
        assertEquals(hb.getChild("left_ear").zRot, ha.getChild("left_ear").zRot);
    }

    private static String superOf(Rules rules, String superName) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Skull", null, superName, null);
        w.visitEnd();
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(w.toByteArray(), Map.of())).accept(n, 0);
        return n.superName;
    }

    @Test
    void oldSkullModelsExtendTheStandInOnlyForModsMadeBefore121() {
        Rules rules = Rules.of("<1.21 extend net/minecraft/class_5598 dev/universalcraft/shim/ClientOldSkullModel");
        rules.source("1.20.1");
        assertEquals("dev/universalcraft/shim/ClientOldSkullModel", superOf(rules, "net/minecraft/class_5598"));
        rules.source("1.21.4");
        assertEquals("net/minecraft/class_5598", superOf(rules, "net/minecraft/class_5598"));
    }
}
