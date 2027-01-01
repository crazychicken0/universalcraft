package dev.universalcraft.core;

import dev.universalcraft.shim.W26PackResources;
import dev.universalcraft.shim.W26PackResourcesSupplier;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PackResourcesSupplierRulesTest {
    @Test
    void legacySupplierAndCustomPackKeepTheirOldContracts() throws IOException {
        Rules rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/world26-26.rules"))
                .stream().filter(line -> line.contains("dev/universalcraft/shim/W26PackResources")).toArray(String[]::new));
        String base = "net/minecraft/server/packs/AbstractPackMetadataResources";
        String supplier = "net/minecraft/server/packs/repository/Pack$ResourcesSupplier";
        String ctor = "(Lnet/minecraft/server/packs/PackLocationInfo;)V";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "test/LegacyPack", null, base, new String[]{supplier});
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", ctor, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, base, "<init>", ctor, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(2, 2);
        method.visitEnd();
        writer.visitEnd();

        rules.sourceNeoForge("1.21.1");
        ClassNode old = new ClassNode();
        new ClassReader(rules.classes(writer.toByteArray(), Map.of())).accept(old, 0);
        assertEquals("dev/universalcraft/shim/W26PackResources", old.superName);
        assertEquals(old.superName, ((MethodInsnNode) old.methods.getFirst().instructions.get(2)).owner);
        assertEquals(List.of("dev/universalcraft/shim/W26PackResourcesSupplier"), old.interfaces);

        rules.source("26.4");
        ClassNode modern = new ClassNode();
        new ClassReader(rules.classes(writer.toByteArray(), Map.of())).accept(modern, 0);
        assertEquals(base, modern.superName);
        assertEquals(List.of(supplier), modern.interfaces);
    }

    @Test
    void readsMetadataFromPrimaryThenStreamsTheFullPack() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var location = new PackLocationInfo("test", Component.literal("test"), PackSource.BUILT_IN, Optional.empty());
        var primary = new TestPack(location);
        var full = new TestPack(location);
        Pack.ResourcesSupplier supplier = new W26PackResourcesSupplier() {
            public PackResources openPrimary(PackLocationInfo info) {
                assertSame(location, info);
                return primary;
            }

            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                assertSame(location, info);
                assertEquals("Example", metadata.description().getString());
                return full;
            }
        };

        Pack.Metadata metadata = Pack.readPackMetadata(location, supplier, PackFormat.of(48), PackType.CLIENT_RESOURCES);
        assertNotNull(metadata);
        assertTrue(primary.closed);
        assertEquals(List.of(full), supplier.openResources(location, metadata).toList());
        assertFalse(full.closed);
        full.close();
    }

    private static final class TestPack extends W26PackResources {
        boolean closed;

        TestPack(PackLocationInfo info) { super(info); }

        public IoSupplier<InputStream> getRootResource(String... path) {
            String json = """
                    {"pack":{"pack_format":48,"description":"Example"}}
                    """;
            return path.length == 1 && path[0].equals("pack.mcmeta")
                    ? () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)) : null;
        }

        public IoSupplier<InputStream> getResource(PackType type, Identifier id) { return null; }
        public void listResources(PackType type, String ns, String path, ResourceOutput output) {}
        public Set<String> getNamespaces(PackType type) { return Set.of("test"); }
        public void close() { closed = true; }
    }
}
