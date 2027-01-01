package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Set;

/**
 * Core shaders moved from old separate GLSL files to 26.4 pipelines with shared includes: an old mod pack that
 * overwrites {@code assets/minecraft/shaders/...} would replace new-format files (or includes that must not have a
 * {@code #version} line) with old ones and stop every vanilla pipeline from compiling. Mod packs keep the resources in
 * their own namespace; only vanilla supplies the game's core shaders.
 */
public final class LegacyShaderOverrides implements PackResources {
    private final PackResources delegate;

    private LegacyShaderOverrides(PackResources delegate) {
        this.delegate = delegate;
    }

    /** Vanilla's pack is left exactly as it is. */
    public static PackResources wrapIfMod(PackResources resources) {
        return "vanilla".equals(resources.packId()) ? resources : new LegacyShaderOverrides(resources);
    }

    static boolean blocked(Identifier id) {
        return "minecraft".equals(id.getNamespace()) && id.getPath().startsWith("shaders/");
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        return blocked(id) ? null : delegate.getResource(type, id);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        delegate.listResources(type, namespace, path, (id, supplier) -> {
            if (!blocked(id)) output.accept(id, supplier);
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return delegate.getNamespaces(type);
    }

    @Override
    public String packId() {
        return delegate.packId();
    }

    @Override
    public Optional<KnownPack> knownPackInfo() {
        return delegate.knownPackInfo();
    }

    @Override
    public PackLocationInfo location() {
        return delegate.location();
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return delegate.getRootResource(path);
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
        return delegate.getMetadataSection(type);
    }

    @Override
    public void close() {
        delegate.close();
    }
}
