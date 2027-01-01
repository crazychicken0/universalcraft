package dev.universalcraft.neo;

import dev.universalcraft.forge.ConfigFile;
import dev.universalcraft.forge.ForgeBootstrap;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLModContainer;
import net.neoforged.fml.loading.moddiscovery.ModFile;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Function;

/** What the NeoForge API layer knows about installed mods, and how it reaches converted ones. */
public final class NeoMods {
    /** The release whose API this layer follows. */
    public static final String NEOFORGE_VERSION = "21.10.64";
    static final String META = "universalcraft:neoforge";

    /** A mod that is not a converted NeoForge mod: it can be found, but has no bus. */
    private static final class Other extends ModContainer {
        Other(IModInfo info) {
            super(info);
        }

        @Override
        public IEventBus getEventBus() {
            return null;
        }
    }

    private static final List<ModFileInfo> FILES = new ArrayList<>();
    private static final List<ModFile> CONVERTED = new ArrayList<>();
    private static final Map<String, ModInfo> INFOS = new LinkedHashMap<>();
    private static final Map<String, ModContainer> CONTAINERS = new LinkedHashMap<>();
    private static final Queue<QueuedWork> LATER = new ArrayDeque<>();
    private static final Queue<DeferredWorldData> WORLD_DATA = new ArrayDeque<>();
    private static final ThreadLocal<Object> WORLD_DATA_OWNER = new ThreadLocal<>();
    private static boolean WORLD_DATA_READY;

    private record QueuedWork(ModContainer mod, Runnable work, Object owner) { }
    private record DeferredWorldData(Object key, ModContainer mod, Runnable work) { }

    private NeoMods() {
    }

    private static synchronized void read() {
        if (!INFOS.isEmpty()) return;
        for (var mod : FabricLoader.getInstance().getAllMods()) {
            var meta = mod.getMetadata();
            CustomValue neo = meta.getCustomValue(META);
            if (neo != null && neo.getAsObject().containsKey("mods")) continue; // below
            ModFileInfo file = new ModFileInfo(new ModFile(meta.getId()), new NeoTable(Map.of("license", String.join(", ", meta.getLicense()))),
                    meta.getVersion().getFriendlyString());
            FILES.add(file);
            List<String> ids = new ArrayList<>(List.of(meta.getId()));
            ids.addAll(meta.getProvides());
            for (String id : ids) INFOS.putIfAbsent(id, file.add(id, meta.getName(), meta.getDescription(), meta.getVersion().getFriendlyString(), new NeoTable(Map.of())));
        }
        // Mods ask for NeoForge itself by this id.
        ModFileInfo self = new ModFileInfo(new ModFile("universalcraft"), new NeoTable(Map.of()), NEOFORGE_VERSION);
        FILES.add(self);
        INFOS.putIfAbsent("neoforge", self.add("neoforge", "NeoForge", "Provided by UniversalCraft", NEOFORGE_VERSION, new NeoTable(Map.of())));
        // Converted mods come last, each after those it depends on.
        ForgeBootstrap.sorted(META).forEach((id, neo) -> {
            if (!neo.containsKey("mods")) return;
            var mod = FabricLoader.getInstance().getModContainer(id).orElseThrow();
            String version = mod.getMetadata().getVersion().getFriendlyString();
            Map<String, Object> toml;
            try {
                Path path = mod.findPath("META-INF/neoforge.mods.toml").orElseThrow();
                toml = ConfigFile.parseTables(Files.readString(path).replace("${file.jarVersion}", version));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            ModFileInfo file = new ModFileInfo(new ModFile(id), new NeoTable(toml), version);
            FILES.add(file);
            CONVERTED.add(file.getFile());
            Map<String, IConfigurable> tables = new HashMap<>();
            for (IConfigurable t : file.getConfigList("mods")) tables.put(t.<String>getConfigElement("modId").orElse(""), t);
            for (CustomValue v : neo.get("mods").getAsArray()) {
                CustomValue.CvObject o = v.getAsObject();
                String modId = o.get("id").getAsString();
                IConfigurable table = tables.getOrDefault(modId, new NeoTable(Map.of()));
                INFOS.put(modId, file.add(modId, o.get("name").getAsString(), table.<String>getConfigElement("description").orElse("MISSING DESCRIPTION"),
                        o.get("version").getAsString(), table));
            }
        });
    }

    public static List<ModFileInfo> files() {
        read();
        return FILES;
    }

    public static List<ModFile> converted() {
        read();
        return CONVERTED;
    }

    public static Map<String, ModInfo> infos() {
        read();
        return INFOS;
    }

    public static synchronized Map<String, ModContainer> containers() {
        if (CONTAINERS.isEmpty()) {
            Set<String> own = new HashSet<>();
            for (ModFile f : converted()) f.getModInfos().forEach(i -> own.add(i.getModId()));
            infos().forEach((id, info) -> CONTAINERS.put(id, own.contains(id) ? new FMLModContainer(info) : new Other(info)));
        }
        return CONTAINERS;
    }

    /** Runs code as NeoForge does while a mod is loading, so that the mod can be looked up. */
    public static void as(ModContainer mod, Runnable action) {
        ModLoadingContext context = ModLoadingContext.get();
        ModContainer before = context.current();
        context.setActiveContainer(mod);
        try {
            action.run();
        } finally {
            context.setActiveContainer(before);
        }
    }

    /** Posts a lifecycle event to every converted mod in load order, then runs the work the listeners queued. */
    public static <T extends Event & IModBusEvent> void post(Function<ModContainer, T> event) {
        boolean commonSetup = false;
        for (ModContainer mod : List.copyOf(containers().values())) if (mod.getEventBus() != null) {
            T current = event.apply(mod);
            commonSetup |= current instanceof FMLCommonSetupEvent;
            mod.acceptEvent(current);
        }
        for (QueuedWork queued; ; ) {
            synchronized (LATER) {
                if ((queued = LATER.poll()) == null) return;
            }
            QueuedWork current = queued;
            try {
                withWorldDataOwner(current, () -> as(current.mod(), current.work()));
            } catch (RuntimeException | Error e) {
                if (commonSetup && worldDataUnavailable(e)) {
                    discardWorldDataWork(current);
                    if (!deferWorldData(current.mod(), current, current.work())) throw e;
                }
                else throw e;
            }
        }
    }

    public static void later(ModContainer mod, Runnable work) {
        synchronized (LATER) {
            LATER.add(new QueuedWork(mod, work, WORLD_DATA_OWNER.get()));
        }
    }

    static void withWorldDataOwner(Object owner, Runnable work) {
        Object before = WORLD_DATA_OWNER.get();
        WORLD_DATA_OWNER.set(owner);
        try {
            work.run();
        } finally {
            if (before == null) WORLD_DATA_OWNER.remove();
            else WORLD_DATA_OWNER.set(before);
        }
    }

    static boolean worldDataUnavailable(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && (message.equals("Tags not bound")
                    || message.startsWith("Enchantments are only known while a world is loaded"))) return true;
        }
        return false;
    }

    /** Runs only common-setup listeners whose world-backed registry or tag read was not ready yet. */
    static void discardWorldDataWork(Object owner) {
        synchronized (LATER) {
            LATER.removeIf(queued -> queued.owner() == owner);
        }
    }

    static boolean deferWorldData(ModContainer mod, Object key, Runnable work) {
        discardWorldDataWork(key);
        synchronized (WORLD_DATA) {
            if (WORLD_DATA_READY) return false;
            if (WORLD_DATA.stream().anyMatch(item -> item.key() == key)) return true;
            WORLD_DATA.add(new DeferredWorldData(key, mod, work));
            return true;
        }
    }

    /** Called when server data is ready, or when a client has joined and received its remote registries and tags. */
    static void worldDataReady() {
        List<DeferredWorldData> deferred;
        synchronized (WORLD_DATA) {
            if (WORLD_DATA_READY) return;
            WORLD_DATA_READY = true;
            deferred = new ArrayList<>(WORLD_DATA);
            WORLD_DATA.clear();
        }
        Throwable failure = null;
        for (DeferredWorldData item : deferred) {
            try {
                withWorldDataOwner(item.key(), () -> as(item.mod(), item.work()));
            } catch (RuntimeException | Error e) {
                if (failure == null) failure = e;
                else failure.addSuppressed(e);
            }
        }
        if (failure instanceof RuntimeException runtime) throw runtime;
        if (failure instanceof Error error) throw error;
    }
}
