package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The old DynamicTexture: an image a mod draws into and uploads. 26.4 looks textures up through providers, so each one
 * registers a provider that shows whatever was uploaded last.
 */
public class NeoDynamicTexture extends NeoAbstractTexture {
    private static final AtomicInteger NAMES = new AtomicInteger();

    private NativeImage pixels;
    private TextureResources resources;

    public NeoDynamicTexture(NativeImage pixels) {
        this.pixels = pixels;
    }

    public NeoDynamicTexture(int width, int height, boolean zeroed) {
        this(new NativeImage(width, height, zeroed));
    }

    public NativeImage getPixels() {
        return pixels;
    }

    public void setPixels(NativeImage image) {
        if (pixels != null && pixels != image) pixels.close();
        pixels = image;
    }

    public void upload() {
        if (pixels == null) return;
        TextureResources old = resources;
        resources = TextureResources.from2dImage(() -> "UniversalCraft dynamic texture", pixels);
        if (old != null) old.close();
    }

    @Override
    public void close() {
        if (resources != null) resources.close();
        resources = null;
        if (pixels != null) pixels.close();
        pixels = null;
    }

    private TextureResources shown() {
        if (resources == null) upload();
        if (resources == null) throw new IllegalStateException("A closed texture is still being drawn");
        return resources;
    }

    /** TextureManager.register(String, DynamicTexture): under a new name in the dynamic folder. */
    public static Identifier registerNamed(TextureManager manager, String name, NeoDynamicTexture texture) {
        Identifier id = Identifier.fromNamespaceAndPath("minecraft", "dynamic/" + name + "_" + NAMES.incrementAndGet());
        registerAt(manager, id, texture);
        return id;
    }

    /** TextureManager.register(id, texture); a texture of another kind has nothing 26.4 could show. */
    public static void registerAt(TextureManager manager, Identifier id, NeoAbstractTexture texture) {
        if (texture instanceof NeoDynamicTexture dynamic) manager.registerProvider(id, dynamic.new Provider());
    }

    private final class Provider implements TextureProvider<State, TextureHandle> {
        @Override
        public State prepareState(ResourceManager manager, Identifier id) {
            return new State();
        }

        @Override
        public State missingState() {
            return new State();
        }

        @Override
        public TextureHandle createTexture(State state, Identifier id) {
            return new TextureHandle() {
                @Override
                public GpuTextureView textureView() {
                    return shown().textureView();
                }

                @Override
                public GpuSampler sampler() {
                    return shown().sampler();
                }
            };
        }

        @Override
        public void dumpContents(Identifier id, Path folder, TextureHandle handle) {
        }

        /** The image stays the mod's: a resource reload releases and creates again. */
        @Override
        public void releaseTexture(TextureHandle handle) {
        }
    }

    private static final class State implements TextureProvider.IntermediaryResources {
        @Override
        public void close() {
        }
    }
}