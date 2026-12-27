package dev.universalcraft.core;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ClientOldCubeMobRenderer;
import dev.universalcraft.shim.ClientOldRenderLayer;
import dev.universalcraft.shim.ClientRenderStates;
import dev.universalcraft.shim.RenderCapture;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.MagmaCube;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Area client28: old render layers, old mob renderers with the magma cube model, and the extend rule with if=. */
class Client28RenderTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final String MOB = "net/minecraft/class_927", CUBE = "dev/universalcraft/shim/ClientOldCubeMobRenderer";

    private static byte[] renderer(String signature) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Cube", signature, MOB, null);
        w.visitEnd();
        return w.toByteArray();
    }

    private static String superOf(Rules rules, byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(bytes, Map.of())).accept(n, 0);
        return n.superName;
    }

    @Test
    void aConditionalExtendRuleLooksAtTheTypeArgumentsOfTheSuperclass() {
        Rules rules = Rules.of("extend " + MOB + " " + CUBE + " if=net/minecraft/class_576");
        assertEquals(CUBE, superOf(rules, renderer("L" + MOB + "<Lnet/minecraft/class_1621;Lnet/minecraft/class_576<Lnet/minecraft/class_1621;>;>;")));
        assertTrue(rules.used.contains("extend " + MOB));
        assertEquals(MOB, superOf(rules, renderer("L" + MOB + "<Lnet/minecraft/class_1621;Lnet/minecraft/class_583<Lnet/minecraft/class_1621;>;>;")), "another model");
        assertEquals(MOB, superOf(rules, renderer(null)), "no signature: the model is unknown");
        // Only the superclass's own arguments count, not those of an interface after it.
        assertEquals(MOB, superOf(rules, renderer("L" + MOB + "<Lnet/minecraft/class_1621;Lnet/minecraft/class_583;>;Lmod/Has<Lnet/minecraft/class_576;>;")));
    }

    @Test
    void aVersionedConditionalExtendRuleHoldsOnlyForOlderMods() {
        Rules rules = Rules.of("<1.21.2 extend " + MOB + " " + CUBE + " if=net/minecraft/class_576");
        byte[] bytes = renderer("L" + MOB + "<Lnet/minecraft/class_1621;Lnet/minecraft/class_576;>;");
        rules.source("1.21.4");
        assertEquals(MOB, superOf(rules, bytes));
        rules.source("1.20.1");
        assertEquals(CUBE, superOf(rules, bytes));
    }

    /** A state as the game makes it once Client28StateMixin is applied (mixins do not run in unit tests). */
    static final class MadeState extends LivingEntityRenderState implements ClientRenderStates.Holder {
        Entity entity;
        float tick;

        @Override
        public Entity universalcraft$entity() {
            return entity;
        }

        @Override
        public float universalcraft$partialTick() {
            return tick;
        }

        @Override
        public void universalcraft$extractedFrom(Entity entity, float partialTick) {
            this.entity = entity;
            tick = partialTick;
        }
    }

    /** A 1.20.1 layer as a mod wrote it, after translation. */
    static final class OldLayer extends ClientOldRenderLayer {
        final List<Object> seen = new ArrayList<>();

        OldLayer() {
            super(null);
        }

        @Override
        public void method_4199(PoseStack poseStack, MultiBufferSource buffers, int light, Entity entity, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            seen.addAll(List.of(buffers, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch));
        }
    }

    private static SubmitNodeCollector refusing(List<String> asked) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(Client28RenderTest.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, (p, m, a) -> {
            asked.add(m.getName());
            return null;
        });
    }

    private static <T> T allocate(Class<T> type) throws Exception {
        var unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        Object u = unsafe.get(null);
        return type.cast(u.getClass().getMethod("allocateInstance", Class.class).invoke(u, type));
    }

    @Test
    void anOldLayerGetsTheEntityAndWhatTheOldRendererPassed() throws Exception {
        OldLayer layer = new OldLayer();
        Entity stand = allocate(ArmorStand.class);
        MadeState state = new MadeState();
        state.universalcraft$extractedFrom(stand, 0.25F);
        state.walkAnimationPos = 1.5F;
        state.walkAnimationSpeed = 0.5F;
        state.ageInTicks = 10.25F;
        List<String> asked = new ArrayList<>();
        layer.submit(new PoseStack(), refusing(asked), 7, state, 30F, 40F);
        assertEquals(9, layer.seen.size());
        assertTrue(layer.seen.get(0) instanceof RenderCapture);
        assertEquals(List.of(7, stand, 1.5F, 0.5F, 0.25F, 10.25F, 30F, 40F), layer.seen.subList(1, 9));
        assertTrue(asked.isEmpty(), "nothing drawn: " + asked);
    }

    @Test
    void anOldLayerDrawsNothingForAStateNotMadeFromAnEntity() {
        OldLayer layer = new OldLayer();
        List<String> asked = new ArrayList<>();
        layer.submit(new PoseStack(), refusing(asked), 7, new LivingEntityRenderState(), 0F, 0F);
        layer.submit(new PoseStack(), refusing(asked), 7, new MadeState(), 0F, 0F);
        assertTrue(layer.seen.isEmpty());
        assertTrue(asked.isEmpty());
        assertNull(ClientRenderStates.entity(new LivingEntityRenderState()));
    }

    /** A 1.20.1 magma-cube-model renderer as a mod wrote it (like Tinkers' TerracubeRenderer), after translation. */
    static final class OldCube extends ClientOldCubeMobRenderer {
        Entity scaled;
        float scaledAt;
        boolean showName;

        OldCube() throws Exception {
            super(allocate(EntityRendererProvider.Context.class), null, 0.25F);
        }

        @Override
        public ResourceLocation method_3931(Entity entity) {
            return ResourceLocation.fromNamespaceAndPath("mod", entity == null ? "none" : "cube");
        }

        @Override
        protected void method_4042(LivingEntity entity, PoseStack poseStack, float partialTick) {
            scaled = entity;
            scaledAt = partialTick;
        }

        @Override
        protected boolean method_3921(Entity entity) {
            return showName;
        }

        void scaleForTest(State state) {
            scale(state, new PoseStack());
        }

        boolean nameForTest(MagmaCube cube) {
            return shouldShowName(cube, 4.0);
        }
    }

    @Test
    void anOldCubeRendererIsAskedWithTheEntity() throws Exception {
        OldCube renderer = new OldCube();
        MagmaCube cube = allocate(MagmaCube.class);
        ClientOldCubeMobRenderer.State state = renderer.createRenderState();
        state.entity = cube;
        state.partialTick = 0.75F;
        assertEquals(ResourceLocation.fromNamespaceAndPath("mod", "cube"), renderer.getTextureLocation(state));
        renderer.scaleForTest(state);
        assertSame(cube, renderer.scaled);
        assertEquals(0.75F, renderer.scaledAt);
        renderer.showName = true;
        assertTrue(renderer.nameForTest(cube));
        renderer.showName = false;
        assertFalse(renderer.nameForTest(cube));
        List<String> asked = new ArrayList<>();
        renderer.submit(renderer.createRenderState(), new PoseStack(), refusing(asked), null);
        assertTrue(asked.isEmpty(), "a state not extracted from a slime draws nothing");
    }
}
