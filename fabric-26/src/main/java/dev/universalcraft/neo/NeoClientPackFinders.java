package dev.universalcraft.neo;

import com.google.common.base.Suppliers;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.RepositorySource;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.reflect.Constructor;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;

/** NeoForge registers additional pack sources once, then asks each source for its packs on every reload. */
public final class NeoClientPackFinders {
    private NeoClientPackFinders() {}

    /** The mod-provided packs of one kind: resource packs of the client, or data packs of a world. */
    public static RepositorySource source(PackType type) {
        return source(add -> post(type, add));
    }

    public static RepositorySource source() {
        return source(PackType.CLIENT_RESOURCES);
    }

    static RepositorySource source(Consumer<Consumer<RepositorySource>> register) {
        // Minecraft constructs the repository early. Wait until first discovery, after mod initialization.
        var sources = Suppliers.memoize(() -> {
            var collected = new LinkedHashSet<RepositorySource>();
            register.accept(collected::add);
            return List.copyOf(collected);
        });
        return output -> sources.get().forEach(source -> {
            try {
                source.loadPacks(output);
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: a mod's pack could not be read; it is missing", e);
            }
        });
    }

    private static void post(PackType type, Consumer<RepositorySource> add) {
        if (NeoMods.converted().isEmpty()) return;
        Constructor<?> constructor;
        try {
            constructor = Class.forName("net.neoforged.neoforge.event.AddPackFindersEvent")
                    .getConstructor(PackType.class, Consumer.class, boolean.class);
        } catch (ClassNotFoundException absent) {
            return; // The carried NeoForge library only includes events referenced by mods.
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Unsupported AddPackFindersEvent constructor", e);
        }
        try {
            NeoMods.post(mod -> {
                try {
                    return (Event & IModBusEvent) constructor.newInstance(type, add, false);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("AddPackFindersEvent", e);
                }
            });
        } catch (RuntimeException | LinkageError e) {
            // A world must still load without a mod's extra packs.
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: a mod could not offer its {} packs; they are missing", type, e);
        }
    }
}
