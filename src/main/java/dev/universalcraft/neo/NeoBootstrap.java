package dev.universalcraft.neo;

import dev.universalcraft.forge.ForgeBootstrap;
import dev.universalcraft.forge.ForgeConditionHooks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import dev.universalcraft.shim.NeoCaps;
import dev.universalcraft.shim.NeoDataMaps;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.javafmlmod.FMLModContainer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Starts converted NeoForge mods in NeoForge's order: construct, register, load configs, common setup, sided setup, messages. */
public final class NeoBootstrap implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static boolean legacyIds;

    /** Whether the entry being registered belongs to a mod from before items and blocks were told their own ids. */
    public static boolean legacyIds() {
        return legacyIds;
    }

    @Override
    public void onInitialize() {
        Map<String, CustomValue.CvObject> mods = ForgeBootstrap.sorted(NeoMods.META);
        mods.values().removeIf(m -> !m.containsKey("mods"));
        if (mods.isEmpty()) return;
        // NeoForge data uses the same converted Forge condition codecs as Forge data packs.
        ForgeConditionHooks.register();
        mods.forEach((fabricId, neo) -> {
            for (CustomValue m : neo.get("mods").getAsArray()) {
                CustomValue.CvObject o = m.getAsObject();
                ModContainer mod = NeoMods.containers().get(o.get("id").getAsString());
                NeoMods.as(mod, () -> construct(o.get("classes").getAsArray(), mod));
            }
            subscribe(neo, NeoMods.containers().get(neo.get("mods").getAsArray().get(0).getAsObject().get("id").getAsString()));
        });
        NeoMods.post(FMLConstructModEvent::new);
        NeoRegistries.register(mods.values());
        NeoDataMaps.register();
        NeoCapabilities.register();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1")) NeoTransfer.join();
        if (FMLEnvironment.dist.isClient()) NeoConfigs.load(ModConfig.Type.CLIENT);
        NeoConfigs.load(ModConfig.Type.COMMON);
        NeoForge.EVENT_BUS.start();
        serverEvents();
        NeoPayloadRegistry.registerServer();
        NeoMods.post(FMLCommonSetupEvent::new);
        if (!FMLEnvironment.dist.isClient()) {
            NeoMods.post(FMLDedicatedServerSetupEvent::new);
            finish();
        }
        LOG.info("Started converted NeoForge mods {}", mods.keySet());
    }

    /** NeoForge posts these around the server's life; connected clients also become world-data ready on join. */
    private static void serverEvents() {
        if (FMLEnvironment.dist.isClient()) {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                    NeoMods.worldDataReady());
        }
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> NeoCaps.invalidateAt(level, entity.getBlockPos()));
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> NeoCaps.invalidateAt(level, entity.getBlockPos()));
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
                NeoHooks.post(RegisterCommandsEvent.class, () -> new RegisterCommandsEvent(dispatcher, selection, context)));
        ServerLifecycleEvents.SERVER_STARTING.register(s -> NeoHooks.post(ServerAboutToStartEvent.class, () -> new ServerAboutToStartEvent(s)));
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            NeoMods.worldDataReady();
            NeoHooks.post(ServerStartingEvent.class, () -> new ServerStartingEvent(s));
            NeoHooks.post(ServerStartedEvent.class, () -> new ServerStartedEvent(s));
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> NeoHooks.post(ServerStoppingEvent.class, () -> new ServerStoppingEvent(s)));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> NeoHooks.post(ServerStoppedEvent.class, () -> new ServerStoppedEvent(s)));
    }

    /** The rest of loading. On a client this waits for client setup. */
    static void finish() {
        NeoMods.post(InterModEnqueueEvent::new);
        NeoMods.post(InterModProcessEvent::new);
        NeoMods.post(FMLLoadCompleteEvent::new);
    }

    private static void construct(CustomValue.CvArray names, ModContainer container) {
        Dist dist = FMLEnvironment.dist;
        List<Class<?>> types = new ArrayList<>();
        try {
            for (CustomValue c : names) {
                // Read @Mod before running static initialisers: a client-only class must not start on a server.
                Class<?> type = Class.forName(c.getAsString(), false, NeoBootstrap.class.getClassLoader());
                if (Arrays.asList(type.getAnnotation(Mod.class).dist()).contains(dist)) types.add(type);
            }
            // Classes for both sides go first, as in NeoForge.
            types.sort(Comparator.comparingInt(t -> -t.getAnnotation(Mod.class).dist().length));
            for (Class<?> type : types) {
                Constructor<?>[] ctors = type.getConstructors();
                if (ctors.length != 1) throw new IllegalStateException(type + " must have exactly one public constructor");
                Object[] args = Arrays.stream(ctors[0].getParameterTypes()).map(p -> {
                    if (p == IEventBus.class) return container.getEventBus();
                    if (p == ModContainer.class || p == FMLModContainer.class) return container;
                    if (p == Dist.class) return dist;
                    throw new IllegalStateException(type + " has an unsupported constructor parameter: " + p.getName());
                }).toArray();
                ctors[0].newInstance(args);
            }
        } catch (InvocationTargetException e) {
            throw new RuntimeException("Converted mod " + container.getModId() + " failed to start", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Converted mod " + container.getModId() + " failed to start", e);
        }
    }

    /** Registers @EventBusSubscriber classes, skipping those meant for the other side without loading them. */
    private static void subscribe(CustomValue.CvObject neo, ModContainer first) {
        Map<String, String> owners = new HashMap<>();
        for (CustomValue m : neo.get("mods").getAsArray()) {
            for (CustomValue c : m.getAsObject().get("classes").getAsArray()) owners.put(c.getAsString(), m.getAsObject().get("id").getAsString());
        }
        for (CustomValue v : neo.get("subscribers").getAsArray()) {
            CustomValue.CvObject s = v.getAsObject();
            Set<String> sides = new HashSet<>();
            s.get("sides").getAsArray().forEach(d -> sides.add(d.getAsString()));
            if (!sides.isEmpty() && !sides.contains(FMLEnvironment.dist.name())) continue;
            String name = s.get("class").getAsString();
            String id = s.containsKey("mod") ? s.get("mod").getAsString() : owners.getOrDefault(name, first.getModId());
            ModContainer mod = NeoMods.containers().get(id);
            if (mod == null || mod.getEventBus() == null) continue; // NeoForge also skips subscribers of mods that are not there
            NeoMods.as(mod, () -> {
                try {
                    NeoEventBus.subscribe(Class.forName(name, true, NeoBootstrap.class.getClassLoader()), mod.getEventBus(), NeoForge.EVENT_BUS);
                } catch (ClassNotFoundException | RuntimeException | LinkageError e) {
                    if (!dev.universalcraft.forge.StartFailures.skipping()) throw new RuntimeException("Converted mod " + mod.getModId() + " failed to start", e);
                    dev.universalcraft.forge.StartFailures.report(mod.getModId(), "registering the event listeners in " + name, e);
                }
            });
        }
    }
}
