package dev.universalcraft.shim;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LegacyShaderOverridesTest {
    private static IoSupplier<InputStream> text(String value) {
        return () -> new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void oldModPackCannotOverrideCoreShadersButKeepsItsOwn() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var location = new PackLocationInfo("moonlight:merged_pack", Component.literal("merged"),
                PackSource.BUILT_IN, Optional.empty());
        var files = new LinkedHashMap<Identifier, IoSupplier<InputStream>>();
        var core = Identifier.parse("minecraft:shaders/include/light.glsl");
        var minecraftModel = Identifier.parse("minecraft:models/item/oak_planks.json");
        var ownShader = Identifier.parse("quark:shaders/core/particle.json");
        files.put(core, text("#version 150\n"));
        files.put(minecraftModel, text("{}"));
        files.put(ownShader, text("{}"));
        var original = new MapPack(location, files);
        PackResources filtered = LegacyShaderOverrides.wrapIfMod(original);
        assertInstanceOf(LegacyShaderOverrides.class, filtered);
        assertEquals("moonlight:merged_pack", filtered.packId());
        assertNull(filtered.getResource(PackType.CLIENT_RESOURCES, core));
        assertNotNull(filtered.getResource(PackType.CLIENT_RESOURCES, minecraftModel));
        assertNotNull(filtered.getResource(PackType.CLIENT_RESOURCES, ownShader));
        var listed = new ArrayList<Identifier>();
        filtered.listResources(PackType.CLIENT_RESOURCES, "minecraft", "", (id, supplier) -> listed.add(id));
        assertEquals(List.of(minecraftModel), listed);
    }

    @Test
    void vanillaPackIsUntouched() {
        SharedConstants.tryDetectVersion();
        var location = new PackLocationInfo("vanilla", Component.literal("vanilla"),
                PackSource.BUILT_IN, Optional.empty());
        var core = Identifier.parse("minecraft:shaders/include/light.glsl");
        var files = new LinkedHashMap<Identifier, IoSupplier<InputStream>>();
        files.put(core, text("#ifndef MINECRAFT_LIGHT_GLSL\n"));
        PackResources vanilla = new MapPack(location, files);
        assertSame(vanilla, LegacyShaderOverrides.wrapIfMod(vanilla));
        assertNotNull(vanilla.getResource(PackType.CLIENT_RESOURCES, core));
    }

    private static final class MapPack implements PackResources {
        private final PackLocationInfo location;
        private final Map<Identifier, IoSupplier<InputStream>> files;

        MapPack(PackLocationInfo location, Map<Identifier, IoSupplier<InputStream>> files) {
            this.location = location;
            this.files = files;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
            return files.get(id);
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
            files.forEach((id, supplier) -> {
                if (id.getNamespace().equals(namespace) && id.getPath().startsWith(path)) output.accept(id, supplier);
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of("minecraft", "quark");
        }

        @Override
        public PackLocationInfo location() {
            return location;
        }

        @Override
        public IoSupplier<InputStream> getRootResource(String... path) {
            return null;
        }

        @Override
        public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
            return null;
        }

        @Override
        public void close() {
        }
    }
}
