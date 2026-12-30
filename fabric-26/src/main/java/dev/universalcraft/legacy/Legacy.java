package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.event.RegistryEvent;
import dev.universalcraft.legacy.forge.fml.common.Mod;
import dev.universalcraft.legacy.forge.fml.common.SidedProxy;
import dev.universalcraft.legacy.forge.fml.common.event.FMLInitializationEvent;
import dev.universalcraft.legacy.forge.fml.common.event.FMLPostInitializationEvent;
import dev.universalcraft.legacy.forge.fml.common.event.FMLPreInitializationEvent;
import dev.universalcraft.legacy.forge.fml.common.eventhandler.SubscribeEvent;
import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import dev.universalcraft.legacy.forge.registries.IForgeRegistry;
import dev.universalcraft.legacy.forge.registries.IForgeRegistryEntry;
import dev.universalcraft.legacy.game.LSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Starts the converted 1.12.2 mods: preInit, the registry events, init and postInit, as Forge ordered them. */
public final class Legacy implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft 1.12");
    private static final Set<String> SAID = new HashSet<>();
    private static final List<Object[]> LISTENERS = new ArrayList<>();
    private static final List<Object[]> REGISTERED_ITEMS = new ArrayList<>();
    private static String currentMod = "minecraft";
    private static MinecraftServer server;

    private record Loaded(String id, List<Class<?>> mods, Map<Class<?>, Object> instances, List<String> subscribers) { }

    public static String currentMod() {
        return currentMod;
    }

    public static Side side() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? Side.CLIENT : Side.SERVER;
    }

    public static MinecraftServer server() {
        return server;
    }

    /** NBT ops that can read and write stacks: with the server's registries once there is one. */
    public static RegistryOps<Tag> ops() {
        RegistryAccess access = server != null ? server.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        return access.createSerializationContext(NbtOps.INSTANCE);
    }

    public static void unsupported(String what) {
        if (SAID.add(what)) LOG.warn("Not supported for 1.12.2 mods yet: {}", what);
    }

    static void linkageError(String what, LinkageError error) {
        if (SAID.add("link:" + what + ":" + error)) {
            LOG.error("Disabled broken 1.12.2 {}: {}", what, error.toString());
        }
    }

    /** As the ones below; {@code what} is only put together when something fails, for calls the game makes all the time. */
    static void guard(java.util.function.Supplier<String> what, Runnable action) {
        try {
            action.run();
        } catch (LinkageError e) {
            linkageError(what.get(), e);
        }
    }

    static <T> T guard(java.util.function.Supplier<String> what, T fallback, java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (LinkageError e) {
            linkageError(what.get(), e);
            return fallback;
        }
    }

    static void guard(String what, Runnable action) {
        try {
            action.run();
        } catch (LinkageError e) {
            linkageError(what, e);
        }
    }

    static <T> T guard(String what, T fallback, java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (LinkageError e) {
            linkageError(what, e);
            return fallback;
        }
    }

    public static void listen(Class<?> type, Object instance) {
        LISTENERS.add(new Object[] {type, instance, currentMod});
    }

    @Override
    public void onInitialize() {
        Map<String, CustomValue> found = new LinkedHashMap<>();
        for (var mod : FabricLoader.getInstance().getAllMods()) {
            CustomValue v = mod.getMetadata().getCustomValue("universalcraft:forge112");
            if (v != null) found.put(mod.getMetadata().getId(), v);
        }
        if (found.isEmpty()) return;
        Components.register();
        PeerMenu.register();
        Net.start();
        ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
        // one type for every tile entity; a set of valid blocks would be copied while still empty, so it is asked instead
        PeerBlockEntity.type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath("universalcraft", "legacy_tile"),
                new BlockEntityType<PeerBlockEntity>((pos, state) -> (PeerBlockEntity) ((net.minecraft.world.level.block.EntityBlock) state.getBlock())
                        .newBlockEntity(pos, state), Set.of()) {
                    @Override
                    public boolean isValid(net.minecraft.world.level.block.state.BlockState state) {
                        return state.getBlock() instanceof PeerBlock && state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock;
                    }
                });
        List<Loaded> mods = new ArrayList<>();
        found.forEach((id, value) -> mods.add(load(id, value.getAsObject())));
        for (Loaded m : mods) each(m, "preInit", new FMLPreInitializationEvent(m.id));
        register("block", mods, Legacy::block);
        register("item", mods, Legacy::item);
        register("sound", mods, this::sound);
        for (Loaded m : mods) each(m, "init", new FMLInitializationEvent());
        for (Loaded m : mods) each(m, "postInit", new FMLPostInitializationEvent());
        registerTabs();
        for (Object[] l : LISTENERS) {
            for (Members.Handler handler : Members.annotated((Class<?>) l[0], SubscribeEvent.class)) {
                if (!RegistryEvent.class.isAssignableFrom(handler.parameter())) {
                    unsupported("the event " + handler.parameter().getSimpleName());
                }
            }
        }
        for (Loaded m : mods) LOG.info("Started 1.12.2 mod {}", m.id);
    }

    private Loaded load(String id, CustomValue.CvObject value) {
        currentMod = id;
        try {
            Map<Class<?>, Object> instances = new LinkedHashMap<>();
            List<Class<?>> classes = new ArrayList<>();
            for (CustomValue name : value.get("mods").getAsArray()) {
                Class<?> type = Class.forName(name.getAsString(), true, Legacy.class.getClassLoader());
                var constructor = type.getDeclaredConstructor();
                constructor.setAccessible(true);
                Object instance = constructor.newInstance();
                classes.add(type);
                instances.put(type, instance);
                for (var field : type.getDeclaredFields()) {
                    field.setAccessible(true);
                    if (field.isAnnotationPresent(Mod.Instance.class)) field.set(instance, instance);
                    SidedProxy proxy = field.getAnnotation(SidedProxy.class);
                    if (proxy == null) continue;
                    String wanted = side() == Side.CLIENT ? proxy.clientSide() : proxy.serverSide();
                    try {
                        field.set(null, Class.forName(wanted, true, Legacy.class.getClassLoader()).getDeclaredConstructor().newInstance());
                    } catch (LinkageError missing) {
                        if (side() != Side.CLIENT) throw missing;
                        unsupported("the client side of " + id + " (" + missing.getMessage() + "); its server proxy is used");
                        field.set(null, Class.forName(proxy.serverSide(), true, Legacy.class.getClassLoader()).getDeclaredConstructor().newInstance());
                    }
                }
            }
            List<String> subscribers = new ArrayList<>();
            for (CustomValue name : value.get("subscribers").getAsArray()) subscribers.add(name.getAsString());
            for (String name : subscribers) {
                try {
                    listen(Class.forName(name, false, Legacy.class.getClassLoader()), null);
                } catch (LinkageError missing) {
                    unsupported("the event subscriber " + name + " (" + missing.getMessage() + ")");
                }
            }
            return new Loaded(id, classes, instances, subscribers);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("The 1.12.2 mod " + id + " could not be constructed", e);
        }
    }

    private void each(Loaded mod, String phase, Object event) {
        currentMod = mod.id;
        for (Class<?> type : mod.mods) {
            for (Members.Handler handler : Members.annotated(type, Mod.EventHandler.class)) {
                if (handler.parameter().isInstance(event)) call(handler, mod.instances.get(type), event, mod.id + " " + phase);
            }
        }
    }

    private static void call(Members.Handler handler, Object on, Object argument, String what) {
        try {
            if (handler.isStatic()) handler.handle().invokeWithArguments(argument);
            else handler.handle().invokeWithArguments(on, argument);
        } catch (Error e) {
            throw e;
        } catch (Throwable e) {
            throw new RuntimeException("The 1.12.2 mod " + what + " failed", e);
        }
    }
    /** Fires {@code RegistryEvent.Register<T>} at every subscriber whose type argument is this registry's. */
    private void register(String kind, List<Loaded> mods, java.util.function.Consumer<Object> sink) {
        String wanted = switch (kind) {
            case "block" -> Block.class.getName();
            case "item" -> Item.class.getName();
            default -> "net.minecraft.sounds.SoundEvent";
        };
        IForgeRegistry<Object> registry = new IForgeRegistry<>() {
            @Override
            public void register(IForgeRegistryEntry<?> entry) {
                sink.accept((Object) entry); // a sound is not one of our entry classes
            }

            @Override
            public Iterator<Object> iterator() {
                return Collections.emptyIterator();
            }
        };
        for (Object[] l : List.copyOf(LISTENERS)) {
            for (Members.Handler handler : Members.annotated((Class<?>) l[0], SubscribeEvent.class)) {
                if (handler.parameter() != RegistryEvent.Register.class || handler.isStatic() != (l[1] == null)) continue;
                if (handler.signature() == null || !handler.signature().contains("<L" + wanted.replace('.', '/') + ";>")) continue;
                currentMod = (String) l[2];
                call(handler, l[1], new RegistryEvent.Register<>(registry), currentMod + " registering " + kind + "s");
            }
        }
    }
    private static void block(Object entry) {
        Block block = (Block) entry;
        if (BuiltInRegistries.BLOCK.getResourceKey(block.peer).isPresent()) return;
        Identifier id = block.getRegistryName();
        Registry.register(BuiltInRegistries.BLOCK, ResourceKey.create(Registries.BLOCK, id), block.peer);
        for (var state : block.peer.getStateDefinition().getPossibleStates()) {
            state.lightEmission = block.field_149784_t;
            state.destroySpeed = block.field_149782_v;
            // Fabric's StateIdTracker already adds states on Registry.register; adding them again doubles server IDs.
            if (net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.getId(state) == -1) {
                net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.add(state);
            }
        }
    }

    /** Forge let a mod make stacks of its items before their registry event; the game needs the item for that. */
    public static void early(Item item) {
        if (item.peer == null && item.getRegistryName() != null) item(item);
    }

    private static void item(Object entry) {
        Item item = (Item) entry;
        if (item.peer != null) return;
        if (item instanceof ItemBlock of) block(of.func_179223_d());
        Identifier id = item.getRegistryName();
        var properties = new net.minecraft.world.item.Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(Math.max(1, Math.min(99, item.maxStackSize)));
        if (item.maxDamage > 0) properties.durability(item.maxDamage);
        if (item instanceof ItemBlock of) {
            item.peer = new PeerBlockItem(of, properties);
            ((PeerBlockItem) item.peer).registerBlocks(net.minecraft.world.item.Item.BY_BLOCK, item.peer);
        } else {
            item.peer = new PeerItem(item, properties);
        }
        Registry.register(BuiltInRegistries.ITEM, id, item.peer);
        REGISTERED_ITEMS.add(new Object[] {item, currentMod});
    }

    private static void registerTabs() {
        Map<CreativeTabs, List<net.minecraft.world.item.Item>> tabItems = new LinkedHashMap<>();
        Map<CreativeTabs, String> tabMod = new LinkedHashMap<>();
        for (Object[] pair : REGISTERED_ITEMS) {
            Item item = (Item) pair[0];
            String mod = (String) pair[1];
            CreativeTabs tab = item.tab != null ? item.tab : (item instanceof ItemBlock of ? of.field_150939_a.tab : null);
            if (tab != null && tab != CreativeTabs.field_78027_g) {
                tabItems.computeIfAbsent(tab, k -> new ArrayList<>()).add(item.peer);
                tabMod.putIfAbsent(tab, mod);
            }
        }
        for (Map.Entry<CreativeTabs, List<net.minecraft.world.item.Item>> entry : tabItems.entrySet()) {
            CreativeTabs tab = entry.getKey();
            List<net.minecraft.world.item.Item> items = List.copyOf(entry.getValue());
            if (items.isEmpty()) continue;
            String mod = tabMod.getOrDefault(tab, "universalcraft");
            String raw = tab.func_78013_b();
            String path = (raw == null ? "tab" : raw.toLowerCase(Locale.ROOT)).replaceAll("[^a-z0-9/._-]", "_");
            if (path.isEmpty()) path = "tab";
            Identifier id = Identifier.fromNamespaceAndPath(mod, path);
            if (BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(id)) {
                int n = 2;
                while (BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(Identifier.fromNamespaceAndPath(mod, path + "_" + n))) n++;
                id = Identifier.fromNamespaceAndPath(mod, path + "_" + n);
            }
            Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id,
                    new CreativeModeTab.Builder(null, -1)
                            .title(Component.translatable(tab.func_78024_c()))
                            .icon(() -> {
                                try {
                                    ItemStack icon = tab.func_78016_d();
                                    if (icon != null && !icon.isEmpty()) return icon;
                                } catch (Throwable ignored) { }
                                return new ItemStack(items.get(0));
                            })
                            .displayItems((parameters, output) -> items.forEach(output::accept))
                            .build());
        }
    }

    private void sound(Object entry) {
        var sound = (net.minecraft.sounds.SoundEvent) entry;
        Registry.register(BuiltInRegistries.SOUND_EVENT, LSound.getRegistryName(sound), sound);
    }
}
