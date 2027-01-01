package dev.universalcraft.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class NeoPackRepositoryMixinTest {
    @Test
    void packRepositoryMixinRestoresNeoForgePackFinderMethod() throws Exception {
        String name = "dev/universalcraft/neo/mixin/PackRepositoryMixin.class";
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in);
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, 0);
            MethodNode method = node.methods.stream().filter(m -> m.name.equals("addPackFinder")).findFirst().orElse(null);
            assertNotNull(method);
            assertEquals("(Lnet/minecraft/server/packs/repository/RepositorySource;)V", method.desc);
            assertTrue(java.util.Arrays.stream(method.instructions.toArray())
                    .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast)
                    .anyMatch(call -> call.owner.equals("java/util/Set") && call.name.equals("add")));
        }
    }

    @Test
    void packRepositoryMixinIsInCommonNeoForgeMixinConfig() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("universalcraft.neo.mixins.json")) {
            assertNotNull(in);
            var config = JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            assertTrue(config.getAsJsonArray("mixins").asList().stream()
                    .anyMatch(entry -> entry.getAsString().equals("PackRepositoryMixin")));
        }
    }
}
