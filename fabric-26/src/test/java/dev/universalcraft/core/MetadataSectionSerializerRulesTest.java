package dev.universalcraft.core;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import dev.universalcraft.shim.W26MetadataSections;
import dev.universalcraft.shim.W26MetadataSerializer;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MetadataSectionSerializerRulesTest {
    @Test
    void convertsBothThePackCallAndTheModsOverride() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.contains("W26Metadata")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String pack = "net/minecraft/server/packs/PackResources";
        String type = "Lnet/minecraft/server/packs/metadata/MetadataSectionType;";
        String old = "(Lnet/minecraft/server/packs/metadata/MetadataSectionSerializer;)Ljava/lang/Object;";
        String legacy = "(Ldev/universalcraft/shim/W26MetadataSerializer;)Ljava/lang/Object;";
        String current = "(" + type + ")Ljava/lang/Object;";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "test/Legacy", null,
                "java/lang/Object", new String[]{pack});
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "getMetadataSection", old, null, null);
        method.visitCode();
        method.visitInsn(Opcodes.ACONST_NULL);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 2);
        method.visitEnd();
        method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read",
                "(L" + pack + ";" + type + ")Ljava/lang/Object;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKEINTERFACE, pack, "getMetadataSection", old, true);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();

        byte[] named = rules.classes(writer.toByteArray(), Map.of());
        var now = new Universe(List.of(Converter.infos(Map.of("test/Legacy.class", named))));
        var converted = new ClassNode();
        new ClassReader(rules.members(named, now)).accept(converted, 0);
        assertTrue(converted.methods.stream().anyMatch(m -> m.desc.equals(legacy)));
        var bridge = converted.methods.stream().filter(m -> m.desc.equals(current)).findFirst().orElseThrow();
        assertEquals(legacy, ((MethodInsnNode) bridge.instructions.get(2)).desc);
        var read = converted.methods.stream().filter(m -> m.name.equals("read")).findFirst().orElseThrow();
        var calls = Arrays.stream(read.instructions.toArray()).filter(MethodInsnNode.class::isInstance)
                .map(MethodInsnNode.class::cast).toList();
        assertEquals("dev/universalcraft/shim/W26MetadataSections", calls.getFirst().owner);
        assertEquals("current", calls.getFirst().name);
        assertEquals(pack, calls.getLast().owner);
        assertEquals(current, calls.getLast().desc);
    }

    @Test
    void preservesVanillaKeyIdentityAndRunsCustomJsonReaders() {
        var vanilla = new MetadataSectionType<>("example", Codec.STRING);
        assertSame(vanilla, W26MetadataSections.current(vanilla));
        var custom = new W26MetadataSerializer<Integer>() {
            public String getMetadataSectionName() { return "custom"; }
            public Integer fromJson(JsonObject json) { return json.get("value").getAsInt(); }
        };
        var json = """
                {"custom":{"value":9},"other":{"value":7}}
                """;
        assertEquals(9, W26MetadataSections.fromStream(custom, new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))));
        assertNull(W26MetadataSections.fromStream(custom, new ByteArrayInputStream("{}".getBytes(StandardCharsets.UTF_8))));
    }
}
