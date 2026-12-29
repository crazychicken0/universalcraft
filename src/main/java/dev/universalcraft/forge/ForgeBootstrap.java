package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.event.lifecycle.FMLDedicatedServerSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Starts converted Forge mods in Forge's order: construct, register, load configs, common setup, sided setup, messages. */
public final class ForgeBootstrap implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final java.util.concurrent.atomic.AtomicBoolean SERVER_SETUP = new java.util.concurrent.atomic.AtomicBoolean();

    @Override
    public void onInitialize() {
        Map<String, CustomValue.CvObject> mods = sorted("universalcraft:forge");
        if (mods.isEmpty()) return;
        net.minecraftforge.common.TierSortingRegistry.init(); // as Forge's own mod does
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(net.minecraftforge.server.ServerLifecycleHooks::setCurrentServer);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(
                server -> net.minecraftforge.server.ServerLifecycleHooks.setCurrentServer(null));
        T13ForgeAttributes.register(); // tinkers13: Forge's attributes, before any mod's entries
        // Forge capabilities meet Fabric's Transfer API, so hoppers and pipes see converted mods' tanks and inventories.
        if (FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1")) ForgeCaps.joinTransfer();
        mods.forEach((id, forge) -> {
            FMLModContainer first = null;
            for (CustomValue m : forge.get("mods").getAsArray()) {
                CustomValue.CvObject o = m.getAsObject();
                FMLModContainer mod = ForgeMods.add(new ForgeMods.Info(o.get("id").getAsString(), o.get("name").getAsString(),
                        FabricLoader.getInstance().getModContainer(id).orElseThrow().getMetadata().getDescription(), o.get("version").getAsString()));
                if (first == null) first = mod;
                ForgeMods.as(mod, () -> {
                    for (CustomValue c : o.get("classes").getAsArray()) {
                        StartFailures.step(mod.getModId(), "constructing " + c.getAsString(), () -> mod.setMod(construct(c.getAsString(), mod)));
                    }
                });
            }
            subscribe(forge.get("subscribers").getAsArray(), first);
            if (forge.containsKey("holders")) ForgeObjectHolders.add(forge.get("holders").getAsArray()); // mantle27
        });
        net.minecraftforge.fml.ModLoader.completed("CONSTRUCT");
        ForgeMods.post(FMLConstructModEvent::new);
        ForgeMods.post(mod -> new net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent());
        ForgeConditionHooks.register();
        StartFailures.step("Forge layer", "data pack registries", () -> ForgeMods.post(mod -> new net.minecraftforge.registries.DataPackRegistryEvent.NewRegistry()));
        StartFailures.step("Forge layer", "registration", ForgeBootstrap::register);
        net.minecraftforge.fml.ModLoader.completed("CREATE_REGISTRIES", "OBJECT_HOLDERS", "INJECT_CAPABILITIES", "UNFREEZE_DATA", "LOAD_REGISTRIES");
        StartFailures.step("Forge layer", "entity attributes", T13ForgeAttributes::addToBuiltTypes); // tinkers13
        StartFailures.step("Forge layer", "after registration", Tinkers11Events::afterRegister); // tinkers11
        if (FMLEnvironment.dist.isClient()) StartFailures.step("Forge layer", "client configs", () -> ForgeMods.loadConfigs(ModConfig.Type.CLIENT, FMLPaths.CONFIGDIR.get()));
        StartFailures.step("Forge layer", "common configs", () -> ForgeMods.loadConfigs(ModConfig.Type.COMMON, FMLPaths.CONFIGDIR.get()));
        if (FMLEnvironment.dist.isClient()) {
            ForgeMods.post(FMLCommonSetupEvent::new);
            LOG.info("Started converted Forge mods {}", mods.keySet());
        } else {
            // 1.21+ keeps enchantments and tag membership in world data. Old Forge mods can read those from common
            // setup, so run that lifecycle stage once the server has loaded its registries and tags.
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                if (!SERVER_SETUP.compareAndSet(false, true)) return;
                ForgeMods.post(FMLCommonSetupEvent::new);
                ForgeMods.post(FMLDedicatedServerSetupEvent::new);
                finish();
                LOG.info("Started converted Forge mods {}", mods.keySet());
            });
        }
    }

    /** The rest of loading. On a client this waits for client setup. */
    static void finish() {
        ForgeMods.post(InterModEnqueueEvent::new);
        ForgeMods.post(InterModProcessEvent::new);
        ForgeMods.post(FMLLoadCompleteEvent::new);
        ForgeMods.finished();
    }

    /** Mods with this custom metadata by id, each after the mods it depends on. */
    public static Map<String, CustomValue.CvObject> sorted(String meta) {
        Map<String, CustomValue.CvObject> found = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        for (var mod : FabricLoader.getInstance().getAllMods()) {
            CustomValue v = mod.getMetadata().getCustomValue(meta);
            if (v != null) found.put(mod.getMetadata().getId(), v.getAsObject());
        }
        Set<String> visiting = new HashSet<>();
        found.keySet().forEach(id -> visit(id, found, out, visiting));
        return out;
    }

    private static void visit(String id, Map<String, CustomValue.CvObject> found, Map<String, CustomValue.CvObject> out, Set<String> visiting) {
        CustomValue.CvObject mod = found.get(id);
        if (mod == null || out.containsKey(id) || !visiting.add(id)) return;
        if (mod.containsKey("after")) for (CustomValue dep : mod.get("after").getAsArray()) visit(dep.getAsString(), found, out, visiting);
        out.put(id, mod);
    }

    private static Object construct(String className, FMLModContainer mod) {
        try {
            Class<?> type = Class.forName(className, true, ForgeBootstrap.class.getClassLoader());
            Constructor<?>[] ctors = type.getConstructors();
            if (ctors.length != 1) throw new IllegalStateException(className + " must have exactly one public constructor");
            Object[] args = Arrays.stream(ctors[0].getParameterTypes()).map(p -> {
                if (p == FMLJavaModLoadingContext.class) return mod.context();
                throw new IllegalStateException(className + " has an unsupported constructor parameter: " + p.getName());
            }).toArray();
            return ctors[0].newInstance(args);
        } catch (InvocationTargetException e) {
            throw new RuntimeException("Converted mod " + mod.getModId() + " failed to start", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Converted mod " + mod.getModId() + " failed to start", e);
        }
    }

    /** Registers @Mod.EventBusSubscriber classes, skipping those meant for the other side without loading them. */
    private static void subscribe(CustomValue.CvArray subscribers, FMLModContainer owner) {
        for (CustomValue v : subscribers) {
            CustomValue.CvObject s = v.getAsObject();
            Set<String> sides = new HashSet<>();
            s.get("sides").getAsArray().forEach(d -> sides.add(d.getAsString()));
            if (!sides.isEmpty() && !sides.contains(FMLEnvironment.dist.name())) continue;
            FMLModContainer mod = s.containsKey("mod") ? ForgeMods.converted(s.get("mod").getAsString()) : owner;
            if (mod == null) continue; // Forge also skips subscribers of mods that are not there
            ForgeMods.as(mod, () -> {
                String name = s.get("class").getAsString();
                try {
                    Class<?> type = Class.forName(name, true, ForgeBootstrap.class.getClassLoader());
                    (s.get("bus").getAsString().equals("MOD") ? mod.getEventBus() : MinecraftForge.EVENT_BUS).register(type);
                } catch (ClassNotFoundException | RuntimeException | LinkageError e) {
                    if (!StartFailures.skipping()) throw new RuntimeException("Converted mod " + mod.getModId() + " failed to start: its event listeners in " + name, e);
                    StartFailures.report(mod.getModId(), "registering the event listeners in " + name, e);
                }
            });
        }
    }

    /** Fires a register event for every registry, in the order the game itself fills them. */
    private static void register() {
        List<ResourceKey<?>> keys = new ArrayList<>();
        Registry<?> fluidTypes = ForgeFluidTypes.registry();
        Registry<?> lootModifiers = ForgeLoot.registry(); // tinkers8
        // Fluid types first: Forge fills its own registries before the game's, and fluids name their type.
        T15Milk.registerType(); // tinkers15: Forge's milk, if a mod enabled it
        ForgeMods.post(mod -> new RegisterEvent(ForgeFluidTypes.KEY, fluidTypes));
        ForgeObjectHolders.apply(fluidTypes); // mantle27
        ForgeMods.post(mod -> new RegisterEvent(ForgeLoot.KEY, lootModifiers));
        ForgeObjectHolders.apply(lootModifiers); // mantle27
        Registry<?> dataSerializers = ForgeDataSerializers.registry(); // tinkers17
        ForgeMods.post(mod -> new RegisterEvent(ForgeDataSerializers.KEY, dataSerializers));
        // Forge fills the attributes first, which effects and items use as they are built (tinkers23).
        keys.add(Registries.ATTRIBUTE);
        ForgeBiomes.serializers(); // client27: listed below, so mods' own modifier types register
        for (Registry<?> r : BuiltInRegistries.REGISTRY) if (r != fluidTypes && r != lootModifiers && !r.key().equals(Registries.ATTRIBUTE)) keys.add(r.key());
        for (ResourceKey<?> key : keys) {
            @SuppressWarnings("unchecked")
            Registry<Object> registry = (Registry<Object>) BuiltInRegistries.REGISTRY.getValue(key.location());
            if (key.equals(Registries.FLUID)) T15Milk.registerFluids(); // tinkers15
            ForgeMods.post(mod -> new RegisterEvent(registry.key(), registry));
            ForgeObjectHolders.apply(registry); // mantle27: Forge fills @ObjectHolder fields after each registry
        }
        ForgeRegistration.checkComplete();
    }
}
