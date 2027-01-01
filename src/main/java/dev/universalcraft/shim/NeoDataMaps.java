package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.forge.StartFailures;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.event.IModBusEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** Ordinary NeoForge data maps, read with the carried API's codecs once the server has bound its tags. */
public final class NeoDataMaps {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft/NeoForge");
    private static final String PACKAGE = "net.neoforged.neoforge.registries.datamaps.";
    private static volatile Map<Object, Map<ResourceKey<?>, Object>> values = Map.of();

    private NeoDataMaps() { }

    public static Object getData(Holder<?> holder, Object type) {
        Map<ResourceKey<?>, Object> entries = values.get(type);
        return entries == null ? null : holder.unwrapKey().map(entries::get).orElse(null);
    }

    /** Use the mod's own DataMapType instances. No NeoForge API jar is required for other launches. */
    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("universalcraft_neoforge_classes")) return;
        List<Definition> types;
        try {
            types = collect();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            if (!StartFailures.skipping()) throw new IllegalStateException("Registering NeoForge data maps failed", e);
            StartFailures.report("neoforge", "registering data maps", e);
            return;
        }
        if (types.isEmpty()) return;
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                load(types, server.registryAccess(), server.getResourceManager()::getResourceStack));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) load(types, server.registryAccess(), resources::getResourceStack);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
    }

    static void clear() {
        values = Map.of();
    }

    private static List<Definition> collect() throws ReflectiveOperationException {
        Class<?> event;
        try {
            event = Class.forName(PACKAGE + "RegisterDataMapTypesEvent");
        } catch (ClassNotFoundException absent) {
            return List.of(); // The carried version predates data maps.
        }
        Class<?> dataMap = Class.forName(PACKAGE + "DataMapType");
        Map<ResourceKey<? extends Registry<?>>, Map<ResourceLocation, Object>> registered = new HashMap<>();
        // NeoForge's own subscriber isn't a converted mod. Supply its public built-ins before the mod events.
        for (Field field : Class.forName(PACKAGE + "builtin.NeoForgeDataMaps").getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != dataMap) continue;
            Object type = field.get(null);
            @SuppressWarnings("unchecked")
            var registry = (ResourceKey<? extends Registry<?>>) dataMap.getMethod("registryKey").invoke(type);
            var id = (ResourceLocation) dataMap.getMethod("id").invoke(type);
            registered.computeIfAbsent(registry, key -> new HashMap<>()).put(id, type);
        }
        ModLoader.postEvent((Event & IModBusEvent) event.getConstructor(Map.class).newInstance(registered));
        List<Definition> types = new ArrayList<>();
        var codec = dataMap.getMethod("codec");
        for (var registry : registered.entrySet()) {
            for (var entry : registry.getValue().entrySet()) {
                Object type = entry.getValue();
                if (type.getClass() != dataMap) {
                    LOG.warn("Skipping advanced NeoForge data map {} with unsupported merge semantics", entry.getKey());
                    continue;
                }
                types.add(new Definition(type, registry.getKey(), entry.getKey(), (Codec<?>) codec.invoke(type)));
            }
        }
        return types;
    }

    record Definition(Object type, ResourceKey<? extends Registry<?>> registry, ResourceLocation id, Codec<?> codec) {
        ResourceLocation file() {
            ResourceLocation key = registry.location();
            String namespace = key.getNamespace().equals("minecraft") ? "" : key.getNamespace() + "/";
            return id.withPath("data_maps/" + namespace + key.getPath() + "/" + id.getPath() + ".json");
        }
    }

    static void load(List<Definition> types, RegistryAccess registries, Function<ResourceLocation, List<Resource>> resources) {
        Map<Object, Map<ResourceKey<?>, Object>> next = new IdentityHashMap<>();
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        for (Definition type : types) {
            var registry = registries.lookup(type.registry());
            if (registry.isEmpty()) continue;
            Map<ResourceKey<?>, Object> entries = Map.of();
            ResourceLocation file = type.file();
            for (Resource resource : resources.apply(file)) {
                try (Reader reader = resource.openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    entries = apply(json, type.codec(), ops, registry.get(), entries);
                } catch (IOException | RuntimeException | LinkageError e) {
                    LOG.warn("Couldn't read NeoForge data map {} from {}", file, resource.sourcePackId(), e);
                }
            }
            next.put(type.type(), entries);
        }
        values = next;
    }

    /** Parse the whole file before applying it, so a broken override cannot erase a lower pack's values. */
    private static <T> Map<ResourceKey<?>, Object> apply(JsonObject json, Codec<T> codec, DynamicOps<JsonElement> ops,
                                                        Registry<?> registry, Map<ResourceKey<?>, Object> entries) {
        checkConditions(json);
        Map<ResourceKey<?>, Object> result = json.has("replace") && json.get("replace").getAsBoolean()
                ? new HashMap<>() : new HashMap<>(entries);
        // Ordinary maps replace previous entries whether or not the optional wrapper specifies "replace".
        Codec<T> entryCodec = Codec.withAlternative(codec.fieldOf("value").codec(), codec);
        for (var entry : json.getAsJsonObject("values").entrySet()) {
            JsonElement input = entry.getValue();
            if (input.isJsonObject()) checkConditions(input.getAsJsonObject());
            T value = entryCodec.parse(ops, input).getOrThrow();
            resolve(registry, entry.getKey(), key -> result.put(key, value));
        }
        if (json.has("remove")) {
            for (JsonElement removal : json.getAsJsonArray("remove")) {
                resolve(registry, removal.getAsString(), result::remove);
            }
        }
        return result;
    }

    private static void checkConditions(JsonObject json) {
        if (json.has("neoforge:conditions") || json.has("fabric:load_conditions")) {
            throw new UnsupportedOperationException("Conditional data maps are unsupported");
        }
    }

    private static <R> void resolve(Registry<R> registry, String name, Consumer<ResourceKey<?>> use) {
        if (name.startsWith("#")) {
            var tag = TagKey.create(registry.key(), ResourceLocation.parse(name.substring(1)));
            for (Holder<R> holder : registry.getTagOrEmpty(tag)) holder.unwrapKey().ifPresent(use);
        } else {
            var key = ResourceKey.create(registry.key(), ResourceLocation.parse(name));
            if (registry.containsKey(key)) use.accept(key);
        }
    }
}
