package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoLayerDefinitionHookTest {
    private static ClassNode read(String name) throws IOException {
        try (var stream = NeoLayerDefinitionHookTest.class.getResourceAsStream("/" + name + ".class")) {
            var node = new ClassNode();
            new ClassReader(stream.readAllBytes()).accept(node, 0);
            return node;
        }
    }

    @Test
    void neoforgeLayerDefinitionsHaveAClientHookToReach() throws IOException {
        // NeoForge's EntityRenderersEvent.RegisterLayerDefinitions calls this hook. The 26.4 port then rewrites its
        // EntityModelLayerRegistry call to Fabric API's ModelLayerRegistry (rule in fabricapi26.rules).
        var hooks = read("net/neoforged/neoforge/client/ClientHooks");
        assertTrue(hooks.methods.stream().anyMatch(m -> m.name.equals("registerLayerDefinition")
                        && m.desc.equals("(Lnet/minecraft/client/model/geom/ModelLayerLocation;Ljava/util/function/Supplier;)V")
                        && (m.access & Opcodes.ACC_PUBLIC) != 0 && (m.access & Opcodes.ACC_STATIC) != 0),
                "ClientHooks.registerLayerDefinition(ModelLayerLocation, Supplier) must exist");
    }

    @Test
    void the26CopyUsesTheRenamedFabricRegistryAndTheHookUsesThatCopy() throws IOException {
        String copy = Files.readString(Path.of("src/main/java/dev/universalcraft/shim/ClientLayers.java"));
        assertTrue(copy.contains("ModelLayerRegistry.registerModelLayer"), "26.4 moved EntityModelLayerRegistry");
        String hook = Files.readString(Path.of("../src/main/java/net/neoforged/neoforge/client/ClientHooks.java"));
        assertTrue(hook.contains("ClientLayers.registerModelLayer"), "the base module cannot call the 1.21.10 registry name");
    }

    @Test
    void theClientPostsNeoForgeLayerRegistration() throws IOException {
        var bootstrap = read("dev/universalcraft/neo/NeoClientBootstrap");
        boolean posts = false;
        for (var method : bootstrap.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof LdcInsnNode ldc
                        && "net.neoforged.neoforge.client.event.EntityRenderersEvent$RegisterLayerDefinitions".equals(ldc.cst)) {
                    posts = true;
                }
            }
        }
        assertTrue(posts, "NeoClientBootstrap must post RegisterLayerDefinitions");
    }
}
