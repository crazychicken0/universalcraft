package dev.universalcraft.core;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.shim.NeoCalls;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class WeightedSpawnCodecTest {
    @Test
    void oldSpawnBoxesDecodeWithFlatWeightsAndOtherListsKeepNestedData() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var structure = WorldgenData.convert("data/demo/worldgen/structure/ship.json", JsonParser.parseString("""
                {"spawn_overrides":{},"spawn_boxes":[{"category":"monster","name":"crew","spawns":[
                  {"type":"minecraft:pillager","weight":5,"minCount":1,"maxCount":1},
                  {"type":"minecraft:vindicator","weight":7,"minCount":2,"maxCount":4}]}]}
                """), "1.21.1", "26.4").getAsJsonObject();
        var json = structure.getAsJsonArray("spawn_boxes").get(0).getAsJsonObject().get("spawns");
        var codec = NeoCalls.weightedListCodec(NeoCalls.spawnerCodec());
        var entries = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
        var first = entries.unwrap().getFirst();
        assertSame(EntityTypes.PILLAGER, first.value().type());
        assertEquals(5, first.weight());
        var second = entries.unwrap().get(1);
        assertEquals(7, second.weight());
        assertEquals(2, second.value().count().minInclusive());
        assertEquals(4, second.value().count().maxInclusive());
        assertEquals(json, codec.encodeStart(JsonOps.INSTANCE, entries).getOrThrow());

        var other = NeoCalls.weightedListCodec(Codec.STRING.fieldOf("key").codec());
        var nested = JsonParser.parseString("""
                [{"weight":3,"data":{"key":"value"}}]
                """);
        assertEquals("value", other.parse(JsonOps.INSTANCE, nested).getOrThrow().unwrap().getFirst().value());
    }

    @Test
    void onlyOldNeoForgeCallsUseTheWeightedListAdapter() throws IOException {
        String list = "net/minecraft/util/random/WeightedList";
        String codec = "Lcom/mojang/serialization/Codec;";
        Rules rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.contains(list + ".codec(")).toArray(String[]::new));
        Universe game;
        try (var stream = getClass().getResourceAsStream("/" + list + ".class")) {
            game = new Universe(List.of(Map.of(list, ClassInfo.read(stream.readAllBytes()))));
        }
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "demo/SpawnBox", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "spawns", "(" + codec + ")" + codec, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, list, "codec", "(" + codec + ")" + codec, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 1);
        method.visitEnd();
        writer.visitEnd();
        for (String version : List.of("1.21.1", "26.4")) {
            rules.sourceNeoForge(version);
            var node = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), game)).accept(node, 0);
            var call = (MethodInsnNode) node.methods.getFirst().instructions.get(1);
            assertEquals(version.equals("1.21.1") ? "dev/universalcraft/shim/NeoCalls" : list, call.owner);
            assertEquals(version.equals("1.21.1") ? "weightedListCodec" : "codec", call.name);
        }
    }
}
