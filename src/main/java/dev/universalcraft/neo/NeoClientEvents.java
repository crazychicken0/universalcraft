package dev.universalcraft.neo;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.reflect.Constructor;

/** Client-side NeoForge mod-bus events fired from target-specific mixins. */
public final class NeoClientEvents {
    private static volatile boolean lookedUpAtlas;
    private static volatile Constructor<?> atlasStitchedCtor;

    private NeoClientEvents() { }

    /** Posts NeoForge's TextureAtlasStitchedEvent after an atlas finishes uploading, when carried by the NeoForge jar. */
    @SuppressWarnings("unchecked")
    public static <E extends Event & IModBusEvent> void textureAtlasStitched(Object atlas) {
        if (atlas == null || NeoMods.converted().isEmpty()) return;
        Constructor<?> ctor = atlasStitchedConstructor(atlas.getClass());
        if (ctor == null) return;
        NeoMods.post(mod -> {
            try {
                return (E) ctor.newInstance(atlas);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("TextureAtlasStitchedEvent", e);
            }
        });
    }

    private static Constructor<?> atlasStitchedConstructor(Class<?> atlasClass) {
        if (lookedUpAtlas) return atlasStitchedCtor;
        synchronized (NeoClientEvents.class) {
            if (lookedUpAtlas) return atlasStitchedCtor;
            try {
                Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent",
                        false, NeoClientEvents.class.getClassLoader());
                atlasStitchedCtor = eventClass.getConstructor(atlasClass);
            } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                atlasStitchedCtor = null;
            }
            lookedUpAtlas = true;
            return atlasStitchedCtor;
        }
    }
}
