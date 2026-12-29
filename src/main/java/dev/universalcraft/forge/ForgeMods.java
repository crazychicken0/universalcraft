package dev.universalcraft.forge;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.forgespi.language.IModInfo;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.Function;

/** What the Forge API layer knows about installed mods, and how it reaches converted ones. */
public final class ForgeMods {
    record Info(String getModId, String getDisplayName, String getDescription, String version) implements IModInfo {
        @Override
        public String getNamespace() {
            return getModId;
        }

        @Override
        public org.apache.maven.artifact.versioning.ArtifactVersion getVersion() {
            return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(version);
        }

        @Override
        public net.minecraftforge.forgespi.language.IModFileInfo getOwningFile() {
            return ForgeModFile.of(getModId);
        }

        @Override
        public java.util.Optional<java.net.URL> getModURL() {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(getModId)
                    .flatMap(m -> m.getMetadata().getContact().get("homepage")).flatMap(page -> {
                        try {
                            return java.util.Optional.of(java.net.URI.create(page).toURL());
                        } catch (IllegalArgumentException | java.net.MalformedURLException e) {
                            return java.util.Optional.empty();
                        }
                    });
        }

        @Override
        public java.util.Optional<String> getLogoFile() {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(getModId).flatMap(m -> m.getMetadata().getIconPath(0));
        }
    }

    /** A mod that is not a converted Forge mod: it can be found, but has no bus or instance. */
    private static final class Other extends ModContainer {
        Other(IModInfo info) {
            super(info);
        }

        @Override
        public boolean matches(Object mod) {
            return false;
        }

        @Override
        public Object getMod() {
            return null;
        }
    }

    private static final Map<String, ModContainer> ALL = new LinkedHashMap<>();
    private static final Map<String, FMLModContainer> CONVERTED = new LinkedHashMap<>();
    private static final List<ModConfig> CONFIGS = new ArrayList<>();
    private static final Queue<Runnable> LATER = new ArrayDeque<>();
    private static final Queue<DeferredWorldData> WORLD_DATA = new ArrayDeque<>();

    private record DeferredWorldData(ModContainer mod, Runnable work) {
    }

    private ForgeMods() {
    }

    public static synchronized Map<String, ModContainer> all() {
        if (ALL.isEmpty()) {
            for (var mod : FabricLoader.getInstance().getAllMods()) {
                var meta = mod.getMetadata();
                Info info = new Info(meta.getId(), meta.getName(), meta.getDescription(), meta.getVersion().getFriendlyString());
                ALL.put(meta.getId(), new Other(info));
                for (String alias : meta.getProvides()) ALL.putIfAbsent(alias, new Other(info));
            }
            // Mods ask for Forge itself by this id.
            ALL.putIfAbsent("forge", new Other(new Info("forge", "Forge", "Provided by UniversalCraft", "47.4.0")));
        }
        return Collections.unmodifiableMap(ALL);
    }

    static synchronized FMLModContainer add(Info info) {
        all();
        FMLModContainer mod = new FMLModContainer(info);
        ALL.put(info.getModId(), mod);
        CONVERTED.put(info.getModId(), mod);
        return mod;
    }

    public static FMLModContainer converted(String id) {
        return CONVERTED.get(id);
    }

    /** Runs code as Forge does while a mod is loading, so that the mod's own bus can be looked up. */
    static void as(ModContainer mod, Runnable action) {
        ModLoadingContext context = ModLoadingContext.get();
        context.setActiveContainer(mod);
        try {
            action.run();
        } finally {
            context.setActiveContainer(null);
        }
    }

    /** Posts one event per converted mod on that mod's bus, in load order, then runs the work the listeners queued. */
    public static void post(Function<ModContainer, ? extends Event> event) {
        for (FMLModContainer mod : List.copyOf(CONVERTED.values())) {
            as(mod, () -> {
                Event e = event.apply(mod);
                try {
                    mod.getEventBus().post(e);
                } catch (RuntimeException | Error x) {
                    throw new RuntimeException("Converted mod " + mod.getModId() + " failed during " + e.getClass().getSimpleName(), x);
                }
            });
        }
        synchronized (LATER) {
            for (Runnable r; (r = LATER.poll()) != null; ) r.run();
        }
    }

    public static void later(Runnable work) {
        synchronized (LATER) {
            LATER.add(work);
        }
    }

    /** Runs only common-setup listeners whose world-backed registry/tag read was not ready yet. */
    static void deferWorldData(ModContainer mod, Runnable work) {
        synchronized (WORLD_DATA) {
            WORLD_DATA.add(new DeferredWorldData(mod, work));
        }
    }

    /** Called after the first server has loaded world registries and tags. */
    public static void worldDataReady() {
        List<DeferredWorldData> deferred;
        synchronized (WORLD_DATA) {
            deferred = new ArrayList<>(WORLD_DATA);
            WORLD_DATA.clear();
        }
        for (DeferredWorldData item : deferred) {
            as(item.mod(), item.work());
        }
    }

    // ---- configs ----

    public static synchronized void addConfig(ModConfig config) {
        CONFIGS.add(config);
    }

    static synchronized void loadConfigs(ModConfig.Type type, Path dir) {
        for (ModConfig c : List.copyOf(CONFIGS)) if (c.getType() == type) c.load(dir);
    }

    /** Called when a world starts, before it is loaded. */
    public static void worldStarting(Path world) {
        loadConfigs(ModConfig.Type.SERVER, world.resolve("serverconfig"));
    }

    public static synchronized void worldStopped() {
        for (ModConfig c : CONFIGS) if (c.getType() == ModConfig.Type.SERVER) c.unload();
    }

    static void finished() {
        MinecraftForge.EVENT_BUS.start();
    }
}
