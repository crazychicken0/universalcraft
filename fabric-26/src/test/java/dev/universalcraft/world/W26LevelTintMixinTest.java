package dev.universalcraft.world;

import dev.universalcraft.world.mixin26.W26LevelTintMixin;
import dev.universalcraft.world.mixin26.W26LevelTintBridgeMixin;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class W26LevelTintMixinTest {
    @Test
    void levelCompatibilityMixinRestoresTheOldCommonTintGetterType() {
        assertTrue(BlockAndTintGetter.class.isAssignableFrom(W26LevelTintMixin.class));
    }

    @Test
    void clientOnlyTintTypeIsNotLoadedByDedicatedServers() throws Exception {
        String config = new String(W26LevelTintMixinTest.class.getResourceAsStream("/universalcraft.world26.mixins.json").readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(config.contains("\"client\": [\"W26LevelTintMixin\"]"));
        assertTrue(config.contains("\"server\": [\"W26LevelTintBridgeMixin\"]"));
        assertTrue(config.contains("\"plugin\": \"dev.universalcraft.StandInPathPlugin\""));
        assertFalse(config.contains("\"mixins\": [\"BlockDescriptionMixin\", \"StateDefinitionBuilderMixin\", \"W26SavedDataStorageAccess\", \"W26LevelTintMixin\"]"));
    }

    @Test
    void commonServerBridgeAddsTheOldInterfaceThroughTheServerSafeStandIn() throws Exception {
        String resource = "/" + W26LevelTintBridgeMixin.class.getName().replace('.', '/') + ".class";
        ClassNode node = new ClassNode();
        try (var input = W26LevelTintMixinTest.class.getResourceAsStream(resource)) {
            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
        }
        assertTrue(node.interfaces.isEmpty());
        List<AnnotationNode> annotations = new java.util.ArrayList<>();
        if (node.visibleAnnotations != null) annotations.addAll(node.visibleAnnotations);
        if (node.invisibleAnnotations != null) annotations.addAll(node.invisibleAnnotations);
        AnnotationNode implementation = annotations.stream()
                .filter(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Implements;"))
                .findFirst().orElseThrow();
        List<?> entries = (List<?>) value(implementation, "value");
        assertEquals(1, entries.size());
        AnnotationNode iface = (AnnotationNode) entries.getFirst();
        Object ifaceValue = value(iface, "iface");
        String ifaceDescriptor = ifaceValue instanceof Type type ? type.getDescriptor()
                : "L" + ((String) ifaceValue).replace('.', '/') + ";";
        assertEquals(Type.getDescriptor(BlockAndTintGetter.class), ifaceDescriptor);
        assertEquals("uc$", value(iface, "prefix"));
        assertTrue(node.methods.stream().allMatch(m -> !m.desc.contains("net/minecraft/client/renderer/block/BlockAndTintGetter")));
    }

    private static Object value(AnnotationNode annotation, String key) {
        for (int i = 0; i < annotation.values.size(); i += 2) if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        throw new AssertionError("Missing annotation value " + key);
    }
}
