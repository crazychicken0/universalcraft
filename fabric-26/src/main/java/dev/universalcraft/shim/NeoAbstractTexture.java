package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;

/**
 * Stand-in for {@code AbstractTexture}, which was replaced by {@link TextureHandle} in 26.x.
 * Lets NeoForge 1.21.1 mods call {@code TextureManager.getTexture(id).setFilter(...)} without crashing.
 */
public class NeoAbstractTexture implements AutoCloseable {
    private final TextureHandle handle;
    private boolean blur;
    private boolean mipmap;

    public NeoAbstractTexture() {
        this.handle = null;
    }

    public NeoAbstractTexture(TextureHandle handle) {
        this.handle = handle;
    }

    public TextureHandle handle() {
        return handle;
    }

    public void setFilter(boolean blur, boolean mipmap) {
        this.blur = blur;
        this.mipmap = mipmap;
    }

    public void bind() {
    }

    public int getId() {
        return 0;
    }

    public void releaseId() {
    }

    public void load(ResourceManager manager) throws IOException {
    }

    public void reset(net.minecraft.client.renderer.texture.TextureManager manager, ResourceManager resources,
            net.minecraft.resources.Identifier id, java.util.concurrent.Executor executor) {
    }

    @Override
    public void close() {
    }
}
