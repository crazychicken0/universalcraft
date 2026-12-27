package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.lang.reflect.Field;
import java.util.function.Predicate;

/**
 * Old mods' own sprite sources (SpriteSources.register), in 26.4's registry of them. An atlas file that names a type
 * nobody registered is dropped whole, with every other texture it lists. The source itself runs guarded: if it uses
 * something 26.4 no longer has, only its own textures are missing.
 */
final class S34SpriteSources {
    private S34SpriteSources() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(String name, Codec<?> codec) {
        MapCodec<Object> old = codec instanceof MapCodec.MapCodecCodec<?> map ? (MapCodec) map.codec() : ((Codec) codec).fieldOf("value");
        MapCodec<Guarded>[] self = new MapCodec[1];
        self[0] = old.xmap(source -> new Guarded(name, (SpriteSource) source, self[0]), Guarded::source);
        Registry registry = BuiltInClientRegistries.SPRITE_SOURCE_TYPE;
        ResourceKey key = ResourceKey.create(ClientRegistries.SPRITE_SOURCE_TYPE, Identifier.parse(name));
        try {
            Registry.register(registry, key, self[0]);
        } catch (IllegalStateException frozen) {
            // Forge's list was a plain map that mods could add to until the first reload.
            thawed((MappedRegistry<?>) registry, () -> Registry.register(registry, key, self[0]));
        }
    }

    private static void thawed(MappedRegistry<?> registry, Runnable run) {
        try {
            Field frozen = MappedRegistry.class.getDeclaredField("frozen");
            frozen.setAccessible(true);
            boolean before = frozen.getBoolean(registry);
            frozen.setBoolean(registry, false);
            try {
                run.run();
            } finally {
                frozen.setBoolean(registry, before);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("UniversalCraft: no MappedRegistry.frozen", e);
        }
    }

    private record Guarded(String name, SpriteSource source, MapCodec<Guarded> codec) implements SpriteSource {
        @Override
        public void run(ResourceManager resources, Output out) {
            try {
                source.run(resources, new Output() {
                    @Override
                    public void add(Identifier id, Resource resource) {
                        out.add(id, resource);
                    }

                    @Override
                    public void add(Identifier id, DiscardableLoader loader) {
                        out.add(id, new DiscardableLoader() {
                            @Override
                            public SpriteContents get(SpriteResourceLoader reader) {
                                try {
                                    return loader.get(reader);
                                } catch (RuntimeException | LinkageError e) {
                                    failed(e);
                                    return null;
                                }
                            }

                            @Override
                            public void discard() {
                                try {
                                    loader.discard();
                                } catch (RuntimeException | LinkageError e) {
                                    failed(e);
                                }
                            }
                        });
                    }

                    @Override
                    public void removeAll(Predicate<Identifier> which) {
                        out.removeAll(which);
                    }
                });
            } catch (RuntimeException | LinkageError e) {
                failed(e);
            }
        }

        private void failed(Throwable e) {
            C27Render.once("sprites:" + name, "the sprite source " + name + " of an old mod does not work here, so the textures it makes are missing: " + e);
        }
    }
}
