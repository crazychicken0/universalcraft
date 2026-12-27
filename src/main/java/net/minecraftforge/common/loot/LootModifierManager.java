// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.loot;

import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.forge.ForgeLoot;
import dev.universalcraft.shim.T6LootCodec;
import dev.universalcraft.shim.T8LootGson;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge's loader of global loot modifiers, a server data reload listener (ForgeLoot adds it each time the data loads,
 * as Forge did). The modifiers that run, and their order, are those listed in every data pack's
 * forge:loot_modifiers/global_loot_modifiers.json in turn ("replace" starts the list again); each is read from
 * data/&lt;ns&gt;/loot_modifiers/&lt;path&gt;.json. Forge read them without registries, which loot needs since 1.21 for
 * enchantments and the like, so they are read with the registries of the data being loaded.
 */
public class LootModifierManager extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    public static final Logger LOGGER = LogManager.getLogger();
    /** Forge's loot Gson: the game's loot codecs for conditions, functions, entries and number providers. */
    public static final Gson GSON_INSTANCE = T8LootGson.create();
    private static final String folder = "loot_modifiers";

    private Map<ResourceLocation, IGlobalLootModifier> registeredLootModifiers = ImmutableMap.of();

    public LootModifierManager() {
    }

    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> out = new HashMap<>();
        FileToIdConverter files = FileToIdConverter.json(folder);
        for (Map.Entry<ResourceLocation, Resource> e : files.listMatchingResources(resourceManager).entrySet()) {
            ResourceLocation id = files.fileToId(e.getKey());
            try (Reader reader = e.getValue().openAsReader()) {
                out.put(id, JsonParser.parseReader(reader));
            } catch (RuntimeException | IOException ex) {
                LOGGER.error("Couldn't parse data file {} from {}", id, e.getKey(), ex);
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resourceList, ResourceManager resourceManager, ProfilerFiller profiler) {
        ImmutableMap.Builder<ResourceLocation, IGlobalLootModifier> builder = ImmutableMap.builder();
        ResourceLocation list = ResourceLocation.fromNamespaceAndPath("forge", "loot_modifiers/global_loot_modifiers.json");
        List<ResourceLocation> finalLocations = new ArrayList<>();
        for (Resource resource : resourceManager.getResourceStack(list)) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.get("replace").getAsBoolean()) finalLocations.clear();
                JsonArray entries = json.get("entries").getAsJsonArray();
                for (JsonElement entry : entries) {
                    ResourceLocation res = ResourceLocation.parse(entry.getAsString());
                    finalLocations.remove(res);
                    finalLocations.add(res);
                }
            } catch (RuntimeException | IOException e) {
                LOGGER.error("Couldn't read global loot modifier list {} in data pack {}", list, resource.sourcePackId(), e);
            }
        }
        DynamicOps<JsonElement> ops = ForgeLoot.loadingOps(JsonOps.INSTANCE);
        finalLocations.forEach(location -> {
            JsonElement json = resourceList.get(location);
            if (json == null) {
                LOGGER.warn("Could not find data file for loot modifier: {}", location);
                return;
            }
            T6LootCodec.withOps(ops, () -> IGlobalLootModifier.DIRECT_CODEC.parse(ops, json))
                    .resultOrPartial(error -> LOGGER.warn("Could not decode GlobalLootModifier with json id {} - error: {}", location, error))
                    .ifPresent(modifier -> builder.put(location, modifier));
        });
        this.registeredLootModifiers = builder.build();
    }

    public Collection<IGlobalLootModifier> getAllLootMods() {
        return registeredLootModifiers.values();
    }
}
