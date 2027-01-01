package dev.universalcraft.core;

import dev.universalcraft.shim.PacketBuffers26;
import dev.universalcraft.shim.T25Bufs;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PacketBuffers26Test {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private final RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);

    @AfterEach
    void release() {
        buffer.release();
    }

    @Test
    void existingCollectionWriterAndListReaderShareTheOriginalRegistryBuffer() {
        List<Integer> sent = List.of(0, 128, -1, 128);
        T25Bufs.writeCollection(buffer, sent, FriendlyByteBuf::writeVarInt);
        T25Bufs.writeCollection(buffer, sent, FriendlyByteBuf::writeVarInt);
        buffer.writeVarInt(0);
        var received = PacketBuffers26.readList(buffer, input -> {
            assertSame(buffer, input);
            assertSame(RegistryAccess.EMPTY, input.registries());
            return input.readVarInt();
        });
        assertEquals(sent, received);
        LinkedHashSet<Integer> set = PacketBuffers26.readCollection(buffer, LinkedHashSet::new, FriendlyByteBuf::readVarInt);
        assertEquals(List.of(0, 128, -1), List.copyOf(set));
        assertTrue(PacketBuffers26.readList(buffer, FriendlyByteBuf::readVarInt).isEmpty());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void mapIdsAndVectorPreservePacketBoundaries() {
        var map = new LinkedHashMap<String, Integer>();
        map.put("first", 128);
        map.put("second", 9);
        PacketBuffers26.writeMap(buffer, map, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
        PacketBuffers26.writeMap(buffer, map, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
        var ids = IntList.of(0, 255, -7);
        var position = new Vec3(-12.25, 0.01, 41.5);
        PacketBuffers26.writeIntIdList(buffer, ids);
        PacketBuffers26.writeVec3(buffer, position);
        buffer.writeByte(42);
        assertEquals(map, PacketBuffers26.readMap(buffer, FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt));
        LinkedHashMap<String, Integer> ordered = PacketBuffers26.readMapWithFactory(buffer, LinkedHashMap::new,
                FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt);
        assertEquals(List.of("first", "second"), List.copyOf(ordered.keySet()));
        assertEquals(ids, PacketBuffers26.readIntIdList(buffer));
        assertEquals(position, PacketBuffers26.readVec3(buffer));
        assertEquals(42, buffer.readByte());
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void invalidCountsFailBeforeAllocatingOrInvokingElementReaders() {
        for (int count : new int[]{-1, Integer.MAX_VALUE}) {
            buffer.writeVarInt(count);
            assertThrows(DecoderException.class, () -> PacketBuffers26.readList(buffer, input -> fail("unexpected element")));
        }
    }

    @Test
    void registryBufferCallsFindTheBaseBufferRule() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/minecraft26.rules"))
                .stream().filter(s -> s.contains("PacketBuffers26.")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String owner = "net/minecraft/network/RegistryFriendlyByteBuf";
        String base = "net/minecraft/network/FriendlyByteBuf";
        String decoder = "Lnet/minecraft/network/codec/StreamDecoder;";
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Recipe", null, "java/lang/Object", null);
        var read = writer.visitMethod(Opcodes.ACC_STATIC, "read", "(L" + owner + ";" + decoder + ")Ljava/util/List;", null, null);
        read.visitCode();
        read.visitVarInsn(Opcodes.ALOAD, 0);
        read.visitVarInsn(Opcodes.ALOAD, 1);
        read.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "readList", "(" + decoder + ")Ljava/util/List;", false);
        read.visitInsn(Opcodes.ARETURN);
        read.visitMaxs(0, 0);
        read.visitEnd();
        writer.visitEnd();
        try (var registry = getClass().getResourceAsStream("/" + owner + ".class");
                var plain = getClass().getResourceAsStream("/" + base + ".class")) {
            var game = new Universe(List.of(Map.of(owner, ClassInfo.read(registry.readAllBytes()), base, ClassInfo.read(plain.readAllBytes()))));
            var converted = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), game)).accept(converted, 0);
            var call = (MethodInsnNode) converted.methods.getFirst().instructions.get(2);
            assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
            assertEquals("dev/universalcraft/shim/PacketBuffers26", call.owner);
            assertEquals("readList", call.name);
            assertEquals("(L" + base + ";" + decoder + ")Ljava/util/List;", call.desc);
        }
    }
}
